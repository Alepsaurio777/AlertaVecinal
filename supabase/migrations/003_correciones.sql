-- SCRIPT de correciones
-- Trigger que se usa en los votos
CREATE OR REPLACE FUNCTION public.sincronizar_voto_incidencia()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_incidencia_id UUID;
    v_delta         INTEGER;
BEGIN
    IF TG_OP = 'INSERT' THEN
        v_incidencia_id := NEW.incidencia_id;
        v_delta         := 1;
    ELSIF TG_OP = 'DELETE' THEN
        v_incidencia_id := OLD.incidencia_id;
        v_delta         := -1;
    ELSE
        RETURN NULL;
    END IF;

    UPDATE public.incidencias
    SET total_votos    = GREATEST(total_votos + v_delta, 0),
        actualizado_en = now(),
        estado         = CASE
            WHEN estado = 'PENDIENTE' AND (total_votos + v_delta) >= 2
                THEN 'EN_REVISION'
            ELSE estado
        END
    WHERE id = v_incidencia_id;

    RETURN NULL;
END;
$$;

UPDATE public.incidencias
SET estado = 'EN_REVISION'
WHERE estado = 'PENDIENTE'
  AND total_votos >= 2;


-- Seguridad y evita que peticiones de clientes sean modificables
GRANT SELECT ON TABLE public.votos_incidencia TO anon;

DROP POLICY IF EXISTS "votos_lectura_autenticada" ON public.votos_incidencia;
CREATE POLICY "votos_lectura_autenticada"
    ON public.votos_incidencia
    FOR SELECT
    TO authenticated
    USING ((SELECT auth.uid()) = usuario_id);


-- Actualizacion y borrado estrictamente por autoriad
CREATE OR REPLACE FUNCTION public.proteger_campos_inmutables_incidencia()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = ''
AS $$
DECLARE
    v_transicion_valida BOOLEAN;
BEGIN
    IF current_user <> 'authenticated' THEN
        RETURN NEW;
    END IF;

    IF TG_OP = 'INSERT' THEN
        NEW.total_votos    := 0;
        NEW.estado         := 'PENDIENTE';
        NEW.creado_en      := now();
        NEW.actualizado_en := now();
        RETURN NEW;
    END IF;

    NEW.id          := OLD.id;
    NEW.autor_id    := OLD.autor_id;
    NEW.total_votos := OLD.total_votos;
    NEW.creado_en   := OLD.creado_en;

    IF NEW.estado IS DISTINCT FROM OLD.estado THEN
        v_transicion_valida :=
            (OLD.estado = 'PENDIENTE'   AND NEW.estado IN ('EN_REVISION', 'RESUELTO')) OR
            (OLD.estado = 'EN_REVISION' AND NEW.estado = 'RESUELTO');

        IF NOT v_transicion_valida THEN
            RAISE EXCEPTION 'Transicion de estado no permitida: % -> %', OLD.estado, NEW.estado;
        END IF;
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_proteger_campos_incidencia ON public.incidencias;
CREATE TRIGGER trg_proteger_campos_incidencia
    BEFORE INSERT OR UPDATE ON public.incidencias
    FOR EACH ROW
    EXECUTE FUNCTION public.proteger_campos_inmutables_incidencia();