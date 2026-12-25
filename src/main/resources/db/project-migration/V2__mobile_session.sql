CREATE TABLE mobile_session (
    access_id UUID PRIMARY KEY,
    refresh_hash VARCHAR(64) NOT NULL UNIQUE,
    usuario_id UUID NOT NULL REFERENCES usuario(id) ON DELETE CASCADE,
    expires_at BIGINT NOT NULL
);
CREATE INDEX mobile_session_expiry ON mobile_session(expires_at);
