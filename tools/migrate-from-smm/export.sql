-- Turns one user's data in a Simple Music Manager database (PostgreSQL) into a Dacapo backup.
-- Reads only. Expects the psql variable user_id. Order is preserved: list order is the order in the app.
WITH link_slots AS (
    SELECT p.id AS piece_id, slot.position, btrim(slot.url) AS url, slot.fallback
    FROM pieces p
    CROSS JOIN LATERAL (VALUES
        (1, p.sheet_music_link, 'sheet'),
        (2, p.lyrics_link, 'lyrics'),
        (3, p.tutorial_link, 'video')
    ) AS slot (position, url, fallback)
    WHERE btrim(COALESCE(slot.url, '')) <> ''
),
piece_links AS (
    -- The old app had three fixed fields, so tabs ended up under "lyrics" and scores under "tutorial".
    -- The address knows better what a link is; the field it was in decides only when the address is unknown.
    SELECT piece_id, json_agg(json_build_object(
        'url', url,
        'kind', CASE
            WHEN url ~* '^https?://([^/]+\.)?musescore\.com' THEN 'sheet'
            WHEN url ~* '^https?://([^/]+\.)?ultimate-guitar\.com' THEN 'tabs'
            WHEN url ~* '^https?://([^/]+\.)?(songtexte|genius|azlyrics)\.com' THEN 'lyrics'
            WHEN url ~* '^https?://([^/]+\.)?(youtube\.com|youtu\.be)' THEN 'video'
            ELSE fallback
        END
    ) ORDER BY position) AS links
    FROM link_slots
    GROUP BY piece_id
),
collection_pieces AS (
    SELECT p.collection_id, json_agg(json_build_object(
        'id', p.id,
        'title', p.name,
        'artist', COALESCE(p.artist, ''),
        'arranger', COALESCE(p.arranged_by, ''),
        'status', CASE p.status WHEN 'playable' THEN 'playable' WHEN 'practicing' THEN 'learning' ELSE 'wished' END,
        'difficulty', p.difficulty,
        'notes', replace(COALESCE(p.notes, ''), E'\r\n', E'\n'),
        'links', COALESCE(l.links, '[]'::json),
        'addedAt', to_char(COALESCE(p.created_at, now() AT TIME ZONE 'UTC'), 'YYYY-MM-DD"T"HH24:MI:SS"Z"')
    ) ORDER BY p.sort, p.id) AS pieces
    FROM pieces p
    LEFT JOIN piece_links l ON l.piece_id = p.id
    GROUP BY p.collection_id
),
instrument_collections AS (
    SELECT c.instrument_id, json_agg(json_build_object(
        'name', c.name,
        'pieces', COALESCE(cp.pieces, '[]'::json)
    ) ORDER BY c.sort, c.id) AS collections
    FROM collections c
    LEFT JOIN collection_pieces cp ON cp.collection_id = c.id
    GROUP BY c.instrument_id
),
compilation_pieces AS (
    SELECT compilation_id, json_agg(piece_id ORDER BY sort, id) AS pieces
    FROM compilation_piece
    GROUP BY compilation_id
)
SELECT json_build_object(
    'format', 'dacapo-backup',
    'version', 1,
    'exportedAt', to_char(now() AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS"Z"'),
    'instruments', COALESCE((
        SELECT json_agg(json_build_object(
            'name', i.name,
            'collections', COALESCE(ic.collections, '[]'::json)
        ) ORDER BY i.sort, i.id)
        FROM instruments i
        LEFT JOIN instrument_collections ic ON ic.instrument_id = i.id
        WHERE i.user_id = :user_id
    ), '[]'::json),
    'setlists', COALESCE((
        SELECT json_agg(json_build_object(
            'name', k.name,
            'pieces', COALESCE(kp.pieces, '[]'::json)
        ) ORDER BY k.sort, k.id)
        FROM compilations k
        LEFT JOIN compilation_pieces kp ON kp.compilation_id = k.id
        WHERE k.user_id = :user_id
    ), '[]'::json)
);
