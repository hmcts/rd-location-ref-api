UPDATE court_venue
SET welsh_court_name = 'Llys Sirol Caerdydd',
    uprn = '100070123456',
    venue_ou_code = 'VOU123456',
    mrd_building_location_id = 'MRD-BLD-385',
    mrd_venue_id = 'MRD-123456789',
    service_url = 'https://service.example.gov.uk',
    fact_url = 'https://fact.example.gov.uk',
    court_status_code = 'OPEN',
    court_open_date = '2021-07-05',
    parent_venue_id = null,
    district_registry_venue_id = null,
    appeal_centre_venue_id = null
WHERE court_venue_id = 15
  AND epimms_id = '123463';


insert into court_venue (court_venue_id, mrd_venue_id, epimms_id, service_code, site_name, created_time, updated_time, region_id, court_type_id, cluster_id, open_for_public, court_address, postcode, phone_number, closed_date, court_location_code, dx_address, welsh_site_name, welsh_court_address, court_status, court_open_date, court_name, venue_name, is_case_management_location, is_hearing_location,location_type,is_temporary_location, external_short_name,welsh_external_short_name)
values(16, 'MRD-123456799', '123456788', 'AAA6', 'Aberdeen Tribunal Hearing Centre 16', '2021-07-05 09:50:46.269032','2021-07-05 09:50:46.269032','4','17', '1',false,'AB7, 54 HUNTLY STREET, ABERDEEN','AB11 1TY',null,null,null,null,null,null,'Closed', null,'ABERDEEN TRIBUNAL HEARING CENTRE 16',null,'Y','N','CTSC','Y', 'Aberdeen Tribunal External','Welsh External Short Name');

INSERT INTO court_venue_name (mrd_venue_id, court_name_type, language_code, name)
VALUES
    ('MRD-123456789', 'SITE', 'EN', 'Aberdeen Tribunal Hearing Centre 7'),
    ('MRD-123456789', 'COURT', 'EN', 'ABERDEEN TRIBUNAL HEARING CENTRE 23'),
    ('MRD-123456789', 'COURT', 'CY', 'Llys Sirol Caerdydd'),
    ('MRD-123456799', 'SITE', 'EN', 'Aberdeen Tribunal Hearing Centre 16')
ON CONFLICT (mrd_venue_id, court_name_type, language_code) DO NOTHING;

INSERT INTO court_venue_address (mrd_venue_id, address_type, language_code, address, post_code, uprn)
VALUES
    ('MRD-123456789', 'MAILING', 'EN', 'AB7, 54 HUNTLY STREET, ABERDEEN', 'AB11 1TY', '100070123456')
ON CONFLICT (mrd_venue_id, address_type, language_code) DO NOTHING;

INSERT INTO court_venue_contact_details (mrd_venue_id, contact_method_code, contact_type, contact_detail)
VALUES
    ('MRD-123456789', 'EMAIL', 'CONTACT_SERVICE', 'contact@example.gov.uk'),
    ('MRD-123456789', 'EMAIL', 'BREATHING_SPACE', 'breathing.space@example.gov.uk')
ON CONFLICT (mrd_venue_id, contact_method_code, contact_type) DO NOTHING;

INSERT INTO court_venue_use_mapping (mrd_venue_id, use_type)
VALUES
    ('MRD-123456789', 'CASE_MANAGEMENT'),
    ('MRD-123456789', 'HEARING'),
    ('MRD-123456789', 'TEMPORARY'),
    ('MRD-123456799', 'CASE_MANAGEMENT')
ON CONFLICT (mrd_venue_id, use_type) DO NOTHING;

INSERT INTO court_venue_reference_code (mrd_venue_id, reference_code_type, reference_code)
VALUES
    ('MRD-123456789', 'VENUE_OU_CODE', 'VOU123456')
ON CONFLICT (mrd_venue_id, reference_code_type) DO NOTHING;

INSERT INTO court_venue_url (mrd_venue_id, url_type, url)
VALUES
    ('MRD-123456789', 'SERVICE', 'https://service.example.gov.uk'),
    ('MRD-123456789', 'FACT', 'https://fact.example.gov.uk')
ON CONFLICT (mrd_venue_id, url_type) DO NOTHING;

-- ensure existing test data has court_status_code set
UPDATE court_venue
SET court_status_code = 'OPEN'
WHERE court_status = 'Open';

UPDATE court_venue
SET court_status_code = 'CLOSED'
WHERE court_status = 'Closed';
