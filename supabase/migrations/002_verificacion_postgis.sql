-- ============================================================================
-- AlertaVecinal - Verificacion segura de PostGIS e indice GiST
-- Ejecuta este script en el SQL Editor despues de 001_esquema_inicial.sql.
-- Usa ROLLBACK al final para no dejar datos basura en tu base.
-- ============================================================================

-- 1. Verifica que la extension PostGIS vive en 'extensions' (y NO en 'public')
SELECT extname, nspname AS esquema
FROM pg_extension e
JOIN pg_namespace n ON n.oid = e.extnamespace
WHERE extname = 'postgis';

-- 2. Verifica que el indice espacial GiST existe sobre incidencias.ubicacion
SELECT indexname, indexdef
FROM pg_indexes
WHERE schemaname = 'public' AND tablename = 'incidencias';

-- 3. Prueba el RPC cerca del Zocalo de Oaxaca (17.0608, -96.7253) con radio de 5 km
EXPLAIN (ANALYZE, BUFFERS)
SELECT *
FROM public.obtener_incidencias_cercanas(17.0608, -96.7253, 5000.0, NULL, NULL, 20);
