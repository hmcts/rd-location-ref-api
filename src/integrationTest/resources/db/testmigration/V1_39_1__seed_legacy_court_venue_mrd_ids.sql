UPDATE court_venue AS venue
SET mrd_venue_id = fixture.mrd_venue_id
FROM (VALUES
    (1, 'MRD-1'),
    (2, 'MRD-2'),
    (3, 'MRD-3'),
    (4, 'MRD-4'),
    (5, 'MRD-5'),
    (6, 'MRD-6'),
    (7, 'MRD-7'),
    (8, 'MRD-8'),
    (9, 'MRD-9'),
    (10, 'MRD-10'),
    (11, 'MRD-11'),
    (12, 'MRD-12'),
    (13, 'MRD-13'),
    (14, 'MRD-14'),
    (15, 'MRD-15')
) AS fixture(court_venue_id, mrd_venue_id)
WHERE venue.court_venue_id = fixture.court_venue_id
  AND (venue.mrd_venue_id IS NULL OR BTRIM(venue.mrd_venue_id) = '');

-- Fallback for any legacy test rows not explicitly listed above.
UPDATE court_venue
SET mrd_venue_id = CONCAT('MRD-', court_venue_id::text)
WHERE mrd_venue_id IS NULL OR BTRIM(mrd_venue_id) = '';
