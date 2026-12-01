ALTER TABLE court_venue ADD COLUMN IF NOT EXISTS court_status_code VARCHAR(32);

ALTER TABLE court_venue ADD COLUMN IF NOT EXISTS epims_id VARCHAR(16);
UPDATE court_venue SET epims_id = epimms_id WHERE epims_id IS NULL;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'court_venue' AND column_name = 'mrd_building_location_id'
    ) AND NOT EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'court_venue' AND column_name = 'mrd_build_location_id'
    ) THEN
        ALTER TABLE court_venue RENAME COLUMN mrd_building_location_id TO mrd_build_location_id;
    END IF;
END $$;
ALTER TABLE court_venue ADD COLUMN IF NOT EXISTS mrd_build_location_id VARCHAR(50);
ALTER TABLE court_venue ADD COLUMN IF NOT EXISTS district_registry_venue_id VARCHAR(16);
ALTER TABLE court_venue ADD COLUMN IF NOT EXISTS appeal_centre_venue_id VARCHAR(16);
ALTER TABLE court_venue ADD COLUMN IF NOT EXISTS is_address VARCHAR(255);
ALTER TABLE court_venue ADD COLUMN IF NOT EXISTS parent_venue_id VARCHAR(50);

DROP VIEW IF EXISTS rdlocationreport.vw_court_venue;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM information_schema.columns
        WHERE table_name = 'court_venue' AND column_name = 'open_for_public' AND data_type = 'boolean'
    ) THEN
        ALTER TABLE court_venue ALTER COLUMN open_for_public TYPE VARCHAR(1)
            USING CASE WHEN open_for_public IS TRUE THEN 'Y'
                       WHEN open_for_public IS FALSE THEN 'N'
                       ELSE NULL END;
    END IF;
END $$;

UPDATE court_venue
SET mrd_venue_id = NULL
WHERE mrd_venue_id = '';

UPDATE court_venue
SET mrd_venue_id = 'MRD-' || court_venue_id
WHERE mrd_venue_id IS NULL;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1
        FROM court_venue
        WHERE mrd_venue_id IS NULL
    ) THEN
        RAISE EXCEPTION 'Cannot make mrd_venue_id primary key: null values exist';
END IF;

    IF EXISTS (
        SELECT 1
        FROM court_venue
        GROUP BY mrd_venue_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'Cannot make mrd_venue_id primary key: duplicate values exist';
END IF;
END $$;

ALTER TABLE court_district_family_jurisdiction_assoc
DROP CONSTRAINT IF EXISTS dfj_court_location_id_fk;

ALTER TABLE court_district_civil_jurisdiction_assoc
DROP CONSTRAINT IF EXISTS dcj_court_location_id_fk;

ALTER TABLE court_venue
DROP CONSTRAINT IF EXISTS court_location_unique;

ALTER TABLE court_venue
DROP CONSTRAINT IF EXISTS court_id_pk;

ALTER TABLE court_venue
DROP CONSTRAINT IF EXISTS court_venue_pkey;

ALTER TABLE court_venue
DROP CONSTRAINT IF EXISTS court_venue_pk;

ALTER TABLE court_venue
  ALTER COLUMN mrd_venue_id SET NOT NULL;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'court_venue_id_uq'
          AND conrelid = 'court_venue'::regclass
    ) THEN
ALTER TABLE court_venue
  ADD CONSTRAINT court_venue_id_uq UNIQUE (court_venue_id);
END IF;
END $$;


ALTER TABLE court_venue
  ADD CONSTRAINT court_venue_pk PRIMARY KEY (mrd_venue_id);

ALTER TABLE court_district_family_jurisdiction_assoc
  ADD CONSTRAINT dfj_court_location_id_fk
    FOREIGN KEY (court_location_id)
      REFERENCES court_venue (court_venue_id);

ALTER TABLE court_district_civil_jurisdiction_assoc
  ADD CONSTRAINT dcj_court_location_id_fk
    FOREIGN KEY (court_location_id)
      REFERENCES court_venue (court_venue_id);

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'court_venue_district_registry_venue_id_fk'
    ) THEN
ALTER TABLE court_venue
  ADD CONSTRAINT court_venue_district_registry_venue_id_fk FOREIGN KEY (district_registry_venue_id)
    REFERENCES court_venue (mrd_venue_id)
    DEFERRABLE INITIALLY DEFERRED;
END IF;
END $$;

CREATE TABLE IF NOT EXISTS court_status (
    court_status_code VARCHAR(32) NOT NULL,
    court_status_desc VARCHAR(256) NOT NULL,
    court_status_desc_cy VARCHAR(256),
    CONSTRAINT court_status_pk PRIMARY KEY (court_status_code)
);

CREATE TABLE IF NOT EXISTS court_name_type (
    court_name_type VARCHAR(64) NOT NULL,
    court_name_type_desc VARCHAR(256),
    court_name_type_desc_cy VARCHAR(256),
    CONSTRAINT court_name_type_pk PRIMARY KEY (court_name_type)
);

CREATE TABLE IF NOT EXISTS contact_method (
    contact_method_code VARCHAR(64) NOT NULL,
    contact_method_desc VARCHAR(256),
    contact_method_desc_cy VARCHAR(256),
    CONSTRAINT contact_method_pk PRIMARY KEY (contact_method_code)
);

CREATE TABLE IF NOT EXISTS contact_type (
    contact_type VARCHAR(64) NOT NULL,
    contact_type_desc VARCHAR(256),
    contact_type_desc_cy VARCHAR(256),
    CONSTRAINT contact_type_pk PRIMARY KEY (contact_type)
);

CREATE TABLE IF NOT EXISTS use_type (
    use_type VARCHAR(64) NOT NULL,
    use_type_desc VARCHAR(256),
    use_type_desc_cy VARCHAR(256),
    CONSTRAINT use_type_pk PRIMARY KEY (use_type)
);

CREATE TABLE IF NOT EXISTS address_type (
    address_type VARCHAR(64) NOT NULL,
    address_type_desc VARCHAR(256),
    address_type_desc_cy VARCHAR(256),
    CONSTRAINT address_type_pk PRIMARY KEY (address_type)
);

CREATE TABLE IF NOT EXISTS reference_code_type (
    reference_code_type VARCHAR(64) NOT NULL,
    reference_code_desc VARCHAR(256),
    reference_code_desc_cy VARCHAR(256),
    CONSTRAINT reference_code_type_pk PRIMARY KEY (reference_code_type)
);

CREATE TABLE IF NOT EXISTS url_type (
    url_type VARCHAR(64) NOT NULL,
    url_type_desc VARCHAR(256),
    url_type_desc_cy VARCHAR(256),
    CONSTRAINT url_type_pk PRIMARY KEY (url_type)
);

INSERT INTO court_status (court_status_code, court_status_desc, court_status_desc_cy)
VALUES ('OPEN', 'Open', NULL), ('CLOSED', 'Closed', NULL)
ON CONFLICT (court_status_code) DO NOTHING;

INSERT INTO court_name_type (court_name_type)
VALUES ('SITE'), ('COURT'), ('VENUE'), ('EXTERNAL_SHORT'),
       ('DISTRICT_REGISTRY_SITE'), ('DISTRICT_REGISTRY_EXTERNAL_SHORT')
ON CONFLICT (court_name_type) DO NOTHING;

INSERT INTO contact_method (contact_method_code)
VALUES ('PHONE'), ('EMAIL')
ON CONFLICT (contact_method_code) DO NOTHING;

INSERT INTO contact_type (contact_type)
VALUES ('CONTACT_SERVICE'), ('BREATHING_SPACE'), ('GENERAL'), ('ADMIN'), ('SUPPORT')
ON CONFLICT (contact_type) DO NOTHING;

INSERT INTO use_type (use_type)
VALUES ('CASE_MANAGEMENT'), ('HEARING'), ('TEMPORARY'), ('NIGHTINGALE'),
       ('DISTRICT_REGISTRY'), ('APPEAL_CENTRE')
ON CONFLICT (use_type) DO NOTHING;

INSERT INTO address_type (address_type)
VALUES ('MAILING')
ON CONFLICT (address_type) DO NOTHING;

INSERT INTO reference_code_type (reference_code_type)
VALUES ('COURT_LOCATION_CODE'), ('VENUE_OU_CODE')
ON CONFLICT (reference_code_type) DO NOTHING;

INSERT INTO url_type (url_type)
VALUES ('SERVICE'), ('FACT')
ON CONFLICT (url_type) DO NOTHING;


DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'court_venue_appeal_centre_venue_id_fk'
    ) THEN
ALTER TABLE court_venue
  ADD CONSTRAINT court_venue_appeal_centre_venue_id_fk FOREIGN KEY (appeal_centre_venue_id)
    REFERENCES court_venue (mrd_venue_id)
    DEFERRABLE INITIALLY DEFERRED;
END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'court_venue_parent_venue_id_fk'
    ) THEN
ALTER TABLE court_venue
  ADD CONSTRAINT court_venue_parent_venue_id_fk FOREIGN KEY (parent_venue_id)
    REFERENCES court_venue (mrd_venue_id)
    DEFERRABLE INITIALLY DEFERRED;
END IF;
END $$;



DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM pg_constraint
        WHERE conname = 'court_venue_court_status_code_fk'
    ) THEN
ALTER TABLE court_venue
  ADD CONSTRAINT court_venue_court_status_code_fk FOREIGN KEY (court_status_code)
    REFERENCES court_status (court_status_code);
END IF;
END $$;

CREATE TABLE IF NOT EXISTS court_venue_reference_code (
                                                        mrd_venue_id VARCHAR(16) NOT NULL,
  reference_code_type VARCHAR(64) NOT NULL,
  reference_code VARCHAR(256) NOT NULL,
  CONSTRAINT court_venue_reference_code_pk PRIMARY KEY (mrd_venue_id, reference_code_type),
  CONSTRAINT court_venue_reference_code_mrd_venue_id_fk FOREIGN KEY (mrd_venue_id)
  REFERENCES court_venue (mrd_venue_id)
  );

CREATE TABLE IF NOT EXISTS court_venue_url (
                                             mrd_venue_id VARCHAR(16) NOT NULL,
  url_type VARCHAR(64) NOT NULL,
  url VARCHAR(1024) NOT NULL,
  CONSTRAINT court_venue_url_pk PRIMARY KEY (mrd_venue_id, url_type),
  CONSTRAINT court_venue_url_mrd_venue_id_fk FOREIGN KEY (mrd_venue_id)
  REFERENCES court_venue (mrd_venue_id)
  );














CREATE TABLE IF NOT EXISTS court_venue_name (
                                              mrd_venue_id VARCHAR(16) NOT NULL,
  court_name_type VARCHAR(64) NOT NULL,
  language_code VARCHAR(10) NOT NULL,
  name VARCHAR(255),
  CONSTRAINT court_venue_name_pk PRIMARY KEY (mrd_venue_id, court_name_type, language_code),
  CONSTRAINT court_venue_name_mrd_venue_id_fk FOREIGN KEY (mrd_venue_id)
  REFERENCES court_venue (mrd_venue_id),
  CONSTRAINT court_venue_name_type_fk FOREIGN KEY (court_name_type)
  REFERENCES court_name_type (court_name_type)
  );

CREATE TABLE IF NOT EXISTS court_venue_address (
                                                 mrd_venue_id VARCHAR(16) NOT NULL,
  address_type VARCHAR(64) NOT NULL,
  language_code VARCHAR(2) NOT NULL DEFAULT 'EN',
  address VARCHAR(512) NOT NULL,
  post_code VARCHAR(8),
  uprn VARCHAR(16),
  CONSTRAINT court_venue_address_pk PRIMARY KEY (mrd_venue_id, address_type, language_code),
  CONSTRAINT court_venue_address_mrd_venue_id_fk FOREIGN KEY (mrd_venue_id)
  REFERENCES court_venue (mrd_venue_id)
  );

CREATE TABLE IF NOT EXISTS court_venue_contact_details (
                                                         mrd_venue_id VARCHAR(16) NOT NULL,
  contact_method_code VARCHAR(64) NOT NULL,
  contact_type VARCHAR(64) NOT NULL,
  contact_detail VARCHAR(255),
  CONSTRAINT court_venue_contact_details_pk PRIMARY KEY (mrd_venue_id, contact_method_code, contact_type),
  CONSTRAINT court_venue_contact_details_mrd_venue_id_fk FOREIGN KEY (mrd_venue_id)
  REFERENCES court_venue (mrd_venue_id),
  CONSTRAINT court_venue_contact_details_method_fk FOREIGN KEY (contact_method_code)
  REFERENCES contact_method (contact_method_code),
  CONSTRAINT court_venue_contact_details_type_fk FOREIGN KEY (contact_type)
  REFERENCES contact_type (contact_type)
  );

CREATE TABLE IF NOT EXISTS court_venue_use_mapping (
                                                     mrd_venue_id VARCHAR(16) NOT NULL,
  use_type VARCHAR(64) NOT NULL,
  CONSTRAINT court_venue_use_mapping_pk PRIMARY KEY (mrd_venue_id, use_type),
  CONSTRAINT court_venue_use_mapping_mrd_venue_id_fk FOREIGN KEY (mrd_venue_id)
  REFERENCES court_venue (mrd_venue_id),
  CONSTRAINT court_venue_use_mapping_type_fk FOREIGN KEY (use_type)
  REFERENCES use_type (use_type)
  );

ALTER TABLE court_venue_address
  ADD CONSTRAINT court_venue_address_type_fk FOREIGN KEY (address_type)
    REFERENCES address_type (address_type);

ALTER TABLE court_venue_reference_code
  ADD CONSTRAINT court_venue_reference_code_type_fk FOREIGN KEY (reference_code_type)
    REFERENCES reference_code_type (reference_code_type);

ALTER TABLE court_venue_url
  ADD CONSTRAINT court_venue_url_type_fk FOREIGN KEY (url_type)
    REFERENCES url_type (url_type);
