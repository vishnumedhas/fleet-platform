CREATE TABLE devices (
  id            VARCHAR(64)  PRIMARY KEY,
  name          VARCHAR(128) NOT NULL,
  location      VARCHAR(128),
  api_key_hash  VARCHAR(128) NOT NULL,
  status        VARCHAR(16)  NOT NULL DEFAULT 'UNKNOWN',
  last_seen_at  DATETIME(3)  NULL,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
);

CREATE TABLE events (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  device_id     VARCHAR(64)  NOT NULL,
  event_id      VARCHAR(64)  NOT NULL,
  type          VARCHAR(64)  NOT NULL,
  event_time    DATETIME(3)  NOT NULL,

  received_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  payload       JSON         NULL,
  status        VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
  attempts      INT          NOT NULL DEFAULT 0,
  locked_until  DATETIME(3)  NULL,
  last_error    VARCHAR(512) NULL,
  UNIQUE KEY uk_device_event (device_id, event_id),
  KEY idx_status_id (status, id),
  KEY idx_device_time (device_id, event_time),
  CONSTRAINT fk_events_device FOREIGN KEY (device_id) REFERENCES devices(id)
);

CREATE TABLE rules (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  name          VARCHAR(128) NOT NULL,
  type          VARCHAR(32)  NOT NULL,

  event_type    VARCHAR(64)  NULL,
  field_name    VARCHAR(64)  NULL,
  operator      VARCHAR(8)   NULL,
  threshold     DOUBLE       NULL,
  duration_sec  INT          NULL,
  severity      VARCHAR(16)  NOT NULL DEFAULT 'MEDIUM',
  operator_name VARCHAR(128) NULL,
  enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
);

CREATE TABLE incidents (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  rule_id          BIGINT       NOT NULL,
  device_id        VARCHAR(64)  NOT NULL,
  status           VARCHAR(16)  NOT NULL DEFAULT 'OPEN',

  severity         VARCHAR(16)  NOT NULL,
  title            VARCHAR(256) NOT NULL,
  dedupe_key       VARCHAR(128) NOT NULL,
  open_flag        TINYINT      NULL DEFAULT 1,
  occurrence_count INT          NOT NULL DEFAULT 1,
  opened_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  acknowledged_at  DATETIME(3)  NULL,
  resolved_at      DATETIME(3)  NULL,
  last_event_at    DATETIME(3)  NULL,
  UNIQUE KEY uk_open_incident (dedupe_key, open_flag),
  KEY idx_incident_status (status),
  CONSTRAINT fk_inc_rule FOREIGN KEY (rule_id) REFERENCES rules(id),
  CONSTRAINT fk_inc_device FOREIGN KEY (device_id) REFERENCES devices(id)
);

CREATE TABLE incident_events (

  incident_id BIGINT NOT NULL,
  event_id    BIGINT NOT NULL,
  PRIMARY KEY (incident_id, event_id),
  CONSTRAINT fk_ie_inc FOREIGN KEY (incident_id) REFERENCES incidents(id),
  CONSTRAINT fk_ie_evt FOREIGN KEY (event_id) REFERENCES events(id)
);

CREATE TABLE notifications (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  incident_id     BIGINT       NOT NULL,
  channel         VARCHAR(32)  NOT NULL DEFAULT 'WEBHOOK',
  status          VARCHAR(16)  NOT NULL DEFAULT 'PENDING',
  attempts        INT          NOT NULL DEFAULT 0,
  next_attempt_at DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  last_error      VARCHAR(512) NULL,
  created_at      DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

  KEY idx_notif_due (status, next_attempt_at),
  CONSTRAINT fk_notif_inc FOREIGN KEY (incident_id) REFERENCES incidents(id)
);

CREATE TABLE rule_evaluations (
  id           BIGINT AUTO_INCREMENT PRIMARY KEY,
  event_id     BIGINT       NULL,
  device_id    VARCHAR(64)  NOT NULL,
  rule_id      BIGINT       NOT NULL,
  matched      BOOLEAN      NOT NULL,
  reason       VARCHAR(256) NOT NULL,
  evaluated_at DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  KEY idx_eval_event (event_id),
  KEY idx_eval_device (device_id, evaluated_at)
);