UPDATE court_venue
SET court_status_code = 'OPEN'
WHERE court_venue_id = 2
  AND mrd_venue_id = 'AKS000002';

INSERT INTO court_venue_name (mrd_venue_id, court_name_type, language_code, name)
VALUES
    ('AKS000002', 'SITE', 'EN', 'Aberdeen Tribunal Hearing Centre 11'),
    ('AKS000002', 'COURT', 'EN', 'Aberdeen Tribunal Hearing Centre 11')
ON CONFLICT (mrd_venue_id, court_name_type, language_code) DO NOTHING;

INSERT INTO court_venue_address (mrd_venue_id, address_type, language_code, address, post_code)
VALUES
    ('AKS000002', 'MAILING', 'EN', 'AB10, 57 HUNTLY STREET, ABERDEEN', 'AB11 5QA')
ON CONFLICT (mrd_venue_id, address_type, language_code) DO NOTHING;
