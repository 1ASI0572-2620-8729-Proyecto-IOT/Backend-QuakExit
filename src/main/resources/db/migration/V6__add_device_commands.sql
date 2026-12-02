CREATE TABLE device_commands (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    device_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL,
    duration_seconds INT NOT NULL,
    requested_at DATETIME(6) NOT NULL,
    delivered_at DATETIME(6) NULL,
    completed_at DATETIME(6) NULL,
    PRIMARY KEY (id),
    INDEX idx_device_command_device_status (device_id, status),
    CONSTRAINT fk_device_command_device FOREIGN KEY (device_id) REFERENCES devices(id)
);
