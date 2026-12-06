-- ============================================================================
-- AlertaVecinal - Migracion inicial replicable (Fase 1)
-- Archivo: supabase/migrations/001_esquema_inicial.sql
-- ============================================================================

-- Habilita PostGIS en el esquema dedicado 'extensions' para no exponer spatial_ref_sys
CREATE EXTENSION IF NOT EXISTS postgis WITH SCHEMA extensions;

-- ----------------------------------------------------------------------------
-- 1. Tablas principales en español declarativo
-- ----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS public.incidencias (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    autor_id UUID NOT NULL DEFAULT auth.uid() REFERENCES auth.users(id) ON DELETE CASCADE,
    titulo TEXT NOT NULL CHECK (char_length(trim(titulo)) BETWEEN 5 AND 100),
    descripcion TEXT NOT NULL CHECK (char_length(trim(descripcion)) BETWEEN 10 AND 500),
    categoria TEXT NOT NULL CHECK (
        categoria IN (
            'BACHE_VIALIDAD',
            'BLOQUEO_VIAL',
            'ALUMBRADO',
            'AGUA_DRENAJE',
            'BASURA_LIMPIEZA',
            'RIESGO_URBANO'
        )
    ),
    estado TEXT NOT NULL DEFAULT 'PENDIENTE' CHECK (
        estado IN ('PENDIENTE', 'EN_REVISION', 'RESUELTO')
    ),
    latitud DOUBLE PRECISION NOT NULL CHECK (latitud BETWEEN -90.0 AND 90.0),
    longitud DOUBLE PRECISION NOT NULL CHECK (longitud BETWEEN -180.0 AND 180.0),
    -- Columna geografica generada automaticamente: orden (longitud, latitud) en SRID 4326
    ubicacion extensions.geography(Point, 4326) GENERATED ALWAYS AS (
        extensions.ST_SetSRID(
            extensions.ST_MakePoint(longitud, latitud),
            4326
        )::extensions.geography
    ) STORED,
    referencia_direccion TEXT,
    ruta_foto TEXT,
    total_votos INTEGER NOT NULL DEFAULT 0 CHECK (total_votos >= 0),
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    actualizado_en TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Clave primaria compuesta: garantiza voto unico por usuario en cada incidencia
CREATE TABLE IF NOT EXISTS public.votos_incidencia (
    incidencia_id UUID NOT NULL REFERENCES public.incidencias(id) ON DELETE CASCADE,
    usuario_id UUID NOT NULL DEFAULT auth.uid() REFERENCES auth.users(id) ON DELETE CASCADE,
    creado_en TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (incidencia_id, usuario_id)
);

-- ----------------------------------------------------------------------------
-- 2. Indices espaciales (GiST) y de consulta frecuente (B-tree)
-- ----------------------------------------------------------------------------
CREATE INDEX IF NOT EXISTS idx_incidencias_ubicacion_gist
    ON public.incidencias USING GIST (ubicacion);

CREATE INDEX IF NOT EXISTS idx_incidencias_autor_id
    ON public.incidencias (autor_id);

CREATE INDEX IF NOT EXISTS idx_incidencias_estado_creado_en
    ON public.incidencias (estado, creado_en DESC);

CREATE INDEX IF NOT EXISTS idx_incidencias_categoria
    ON public.incidencias (categoria);

CREATE INDEX IF NOT EXISTS idx_votos_incidencia_usuario_id
    ON public.votos_incidencia (usuario_id);

-- ----------------------------------------------------------------------------
-- 3. Triggers de integridad y contador delta atomico (sin race conditions)
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.actualizar_fecha_incidencia()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = ''
AS $$
BEGIN
    NEW.actualizado_en := now();
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_incidencias_actualizado_en ON public.incidencias;
CREATE TRIGGER trg_incidencias_actualizado_en
    BEFORE UPDATE ON public.incidencias
    FOR EACH ROW
    EXECUTE FUNCTION public.actualizar_fecha_incidencia();

-- Impide que un cliente autenticado altere autor_id o total_votos manualmente
CREATE OR REPLACE FUNCTION public.proteger_campos_inmutables_incidencia()
RETURNS TRIGGER
LANGUAGE plpgsql
SET search_path = ''
AS $$
BEGIN
    IF current_user = 'authenticated' THEN
        NEW.autor_id := OLD.autor_id;
        NEW.total_votos := OLD.total_votos;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_proteger_campos_incidencia ON public.incidencias;
CREATE TRIGGER trg_proteger_campos_incidencia
    BEFORE UPDATE ON public.incidencias
    FOR EACH ROW
    EXECUTE FUNCTION public.proteger_campos_inmutables_incidencia();

-- Suma/resta 1 de forma atomica y promueve PENDIENTE -> EN_REVISION al llegar a 3 votos
CREATE OR REPLACE FUNCTION public.sincronizar_voto_incidencia()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = ''
AS $$
DECLARE
    v_incidencia_id UUID;
    v_delta INTEGER;
BEGIN
    IF TG_OP = 'INSERT' THEN
        v_incidencia_id := NEW.incidencia_id;
        v_delta := 1;
    ELSIF TG_OP = 'DELETE' THEN
        v_incidencia_id := OLD.incidencia_id;
        v_delta := -1;
    ELSE
        RETURN NULL;
    END IF;

    UPDATE public.incidencias
    SET
        total_votos = GREATEST(total_votos + v_delta, 0),
        estado = CASE
            WHEN estado = 'PENDIENTE' AND (total_votos + v_delta) >= 3 THEN 'EN_REVISION'
            ELSE estado
        END,
        actualizado_en = now()
    WHERE id = v_incidencia_id;

    RETURN NULL;
END;
$$;

DROP TRIGGER IF EXISTS trg_votos_incidencia_delta ON public.votos_incidencia;
CREATE TRIGGER trg_votos_incidencia_delta
    AFTER INSERT OR DELETE ON public.votos_incidencia
    FOR EACH ROW
    EXECUTE FUNCTION public.sincronizar_voto_incidencia();

-- ----------------------------------------------------------------------------
-- 4. Funcion RPC geoespacial con ST_DWithin (usa el indice GiST)
-- ----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION public.obtener_incidencias_cercanas(
    p_latitud DOUBLE PRECISION,
    p_longitud DOUBLE PRECISION,
    p_radio_metros DOUBLE PRECISION DEFAULT 5000.0,
    p_categoria TEXT DEFAULT NULL,
    p_estado TEXT DEFAULT NULL,
    p_limite INTEGER DEFAULT 100
)
RETURNS TABLE (
    id UUID,
    autor_id UUID,
    titulo TEXT,
    descripcion TEXT,
    categoria TEXT,
    estado TEXT,
    latitud DOUBLE PRECISION,
    longitud DOUBLE PRECISION,
    referencia_direccion TEXT,
    ruta_foto TEXT,
    total_votos INTEGER,
    usuario_voto BOOLEAN,
    distancia_metros DOUBLE PRECISION,
    creado_en TIMESTAMPTZ,
    actualizado_en TIMESTAMPTZ
)
LANGUAGE sql
STABLE
SECURITY INVOKER
SET search_path = ''
AS $$
    WITH origen AS (
        SELECT extensions.ST_SetSRID(
            extensions.ST_MakePoint(p_longitud, p_latitud),
            4326
        )::extensions.geography AS punto
    )
    SELECT
        i.id,
        i.autor_id,
        i.titulo,
        i.descripcion,
        i.categoria,
        i.estado,
        i.latitud,
        i.longitud,
        i.referencia_direccion,
        i.ruta_foto,
        i.total_votos,
        EXISTS (
            SELECT 1
            FROM public.votos_incidencia v
            WHERE v.incidencia_id = i.id
              AND v.usuario_id = (SELECT auth.uid())
        ) AS usuario_voto,
        extensions.ST_Distance(i.ubicacion, o.punto) AS distancia_metros,
        i.creado_en,
        i.actualizado_en
    FROM public.incidencias i
    CROSS JOIN origen o
    WHERE extensions.ST_DWithin(i.ubicacion, o.punto, p_radio_metros)
      AND (p_categoria IS NULL OR i.categoria = p_categoria)
      AND (p_estado IS NULL OR i.estado = p_estado)
    ORDER BY distancia_metros ASC, i.creado_en DESC
    LIMIT LEAST(GREATEST(p_limite, 1), 200);
$$;

GRANT EXECUTE ON FUNCTION public.obtener_incidencias_cercanas(
    DOUBLE PRECISION, DOUBLE PRECISION, DOUBLE PRECISION, TEXT, TEXT, INTEGER
) TO anon, authenticated;

-- ----------------------------------------------------------------------------
-- 5. Politicas Row Level Security (RLS) optimizadas con (SELECT auth.uid())
-- ----------------------------------------------------------------------------
ALTER TABLE public.incidencias ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.votos_incidencia ENABLE ROW LEVEL SECURITY;

REVOKE ALL ON TABLE public.incidencias FROM anon, authenticated;
GRANT SELECT ON TABLE public.incidencias TO anon;
GRANT SELECT, INSERT, UPDATE, DELETE ON TABLE public.incidencias TO authenticated;

REVOKE ALL ON TABLE public.votos_incidencia FROM anon, authenticated;
GRANT SELECT, INSERT, DELETE ON TABLE public.votos_incidencia TO authenticated;

-- Lectura publica controlada
DROP POLICY IF EXISTS "incidencias_lectura_publica" ON public.incidencias;
CREATE POLICY "incidencias_lectura_publica"
    ON public.incidencias FOR SELECT
    TO anon, authenticated
    USING (true);

-- Insercion restringida a usuarios autenticados como propios autores
DROP POLICY IF EXISTS "incidencias_insercion_autenticada" ON public.incidencias;
CREATE POLICY "incidencias_insercion_autenticada"
    ON public.incidencias FOR INSERT
    TO authenticated
    WITH CHECK ((SELECT auth.uid()) = autor_id);

-- Actualizacion y borrado estrictamente por autoria
DROP POLICY IF EXISTS "incidencias_actualizacion_autor" ON public.incidencias;
CREATE POLICY "incidencias_actualizacion_autor"
    ON public.incidencias FOR UPDATE
    TO authenticated
    USING ((SELECT auth.uid()) = autor_id)
    WITH CHECK ((SELECT auth.uid()) = autor_id);

DROP POLICY IF EXISTS "incidencias_eliminacion_autor" ON public.incidencias;
CREATE POLICY "incidencias_eliminacion_autor"
    ON public.incidencias FOR DELETE
    TO authenticated
    USING ((SELECT auth.uid()) = autor_id);

-- Votos: lectura autenticada; insertar/quitar solo el propio voto
DROP POLICY IF EXISTS "votos_lectura_autenticada" ON public.votos_incidencia;
CREATE POLICY "votos_lectura_autenticada"
    ON public.votos_incidencia FOR SELECT
    TO authenticated
    USING (true);

DROP POLICY IF EXISTS "votos_insercion_propia" ON public.votos_incidencia;
CREATE POLICY "votos_insercion_propia"
    ON public.votos_incidencia FOR INSERT
    TO authenticated
    WITH CHECK ((SELECT auth.uid()) = usuario_id);

DROP POLICY IF EXISTS "votos_eliminacion_propia" ON public.votos_incidencia;
CREATE POLICY "votos_eliminacion_propia"
    ON public.votos_incidencia FOR DELETE
    TO authenticated
    USING ((SELECT auth.uid()) = usuario_id);

-- ----------------------------------------------------------------------------
-- 6. Storage: bucket fotos-incidencias + RLS para upsert idempotente
-- ----------------------------------------------------------------------------
INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES (
    'fotos-incidencias',
    'fotos-incidencias',
    true,
    2097152, -- 2 MB maximo
    ARRAY['image/webp', 'image/jpeg']
)
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS "fotos_lectura_publica" ON storage.objects;
CREATE POLICY "fotos_lectura_publica"
    ON storage.objects FOR SELECT
    TO anon, authenticated
    USING (bucket_id = 'fotos-incidencias');

DROP POLICY IF EXISTS "fotos_subida_carpeta_propia" ON storage.objects;
CREATE POLICY "fotos_subida_carpeta_propia"
    ON storage.objects FOR INSERT
    TO authenticated
    WITH CHECK (
        bucket_id = 'fotos-incidencias'
        AND (storage.foldername(name))[1] = (SELECT auth.uid())::text
        AND lower(storage.extension(name)) IN ('webp', 'jpg', 'jpeg')
    );

-- Requerida para que upsert = true funcione en reintentos de WorkManager
DROP POLICY IF EXISTS "fotos_actualizacion_carpeta_propia" ON storage.objects;
CREATE POLICY "fotos_actualizacion_carpeta_propia"
    ON storage.objects FOR UPDATE
    TO authenticated
    USING (
        bucket_id = 'fotos-incidencias'
        AND (storage.foldername(name))[1] = (SELECT auth.uid())::text
    )
    WITH CHECK (
        bucket_id = 'fotos-incidencias'
        AND (storage.foldername(name))[1] = (SELECT auth.uid())::text
    );

DROP POLICY IF EXISTS "fotos_eliminacion_carpeta_propia" ON storage.objects;
CREATE POLICY "fotos_eliminacion_carpeta_propia"
    ON storage.objects FOR DELETE
    TO authenticated
    USING (
        bucket_id = 'fotos-incidencias'
        AND (storage.foldername(name))[1] = (SELECT auth.uid())::text
    );

-- ----------------------------------------------------------------------------
-- 7. Realtime para sincronizacion en vivo entre dispositivos
-- ----------------------------------------------------------------------------
ALTER TABLE public.incidencias REPLICA IDENTITY FULL;
-- Solo agrega la tabla si aun no esta publicada (permite re-ejecutar la migracion)
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_publication_tables
        WHERE pubname = 'supabase_realtime'
          AND schemaname = 'public'
          AND tablename = 'incidencias'
    ) THEN
        ALTER PUBLICATION supabase_realtime ADD TABLE public.incidencias;
    END IF;
END;
$$;
