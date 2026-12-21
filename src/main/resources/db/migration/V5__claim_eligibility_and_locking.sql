-- Phase 2: claims remember the cover type requested and the eligibility result at registration,
-- and carry a version column for optimistic locking (two agents cannot silently overwrite each other).
ALTER TABLE claims
    ADD COLUMN service_type       VARCHAR(30) NULL,
    ADD COLUMN eligibility_result VARCHAR(20) NULL,
    ADD COLUMN version            BIGINT      NOT NULL DEFAULT 0;

CREATE INDEX idx_claims_assignee ON claims (assigned_to_id, status);
CREATE INDEX idx_claims_vehicle_incident ON claims (vehicle_id, incident_date);
