-- ============================================
-- V1__create_approval_request_table.sql
-- ============================================

CREATE TABLE approval_request (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    request_type VARCHAR(50) NOT NULL,
    requester_user_id VARCHAR(100) NOT NULL,
    requester_username VARCHAR(255) NOT NULL,
    requester_role VARCHAR(50) NOT NULL,
    branch_id VARCHAR(50) NOT NULL,
    rental_id VARCHAR(100),
    requested_value DECIMAL(10,2),
    reason TEXT,
    request_details JSON,
    status VARCHAR(20) NOT NULL,
    required_approver_role VARCHAR(50) NOT NULL,
    workflow_id VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    expires_at TIMESTAMP,
    approved_by VARCHAR(100),
    approved_at TIMESTAMP,
    approver_comments TEXT,
    
    INDEX idx_status (status),
    INDEX idx_branch_status (branch_id, status),
    INDEX idx_requester (requester_user_id, status),
    INDEX idx_workflow_id (workflow_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE approval_notification (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    approval_request_id BIGINT NOT NULL,
    notified_user_id VARCHAR(100) NOT NULL,
    notified_role VARCHAR(50) NOT NULL,
    notification_sent_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    read_at TIMESTAMP,
    
    FOREIGN KEY (approval_request_id) REFERENCES approval_request(id) ON DELETE CASCADE,
    INDEX idx_user_unread (notified_user_id, read_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================
-- V2__create_role_hierarchy_table.sql
-- ============================================

CREATE TABLE role_hierarchy (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role VARCHAR(50) NOT NULL,
    can_approve_for_role VARCHAR(50) NOT NULL,
    hierarchy_level INT NOT NULL,
    
    UNIQUE KEY uk_role_hierarchy_roles (role, can_approve_for_role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Insert role hierarchy data
INSERT INTO role_hierarchy (role, can_approve_for_role, hierarchy_level) VALUES
('BRANCH_REGIONAL_MANAGER', 'BRANCH_SUPERVISOR', 4),
('BRANCH_REGIONAL_MANAGER', 'BRANCH_MANAGER', 4),
('BRANCH_REGIONAL_MANAGER', 'BRANCH_STAFF', 4),
('BRANCH_SUPERVISOR', 'BRANCH_MANAGER', 3),
('BRANCH_SUPERVISOR', 'BRANCH_STAFF', 3),
('BRANCH_MANAGER', 'BRANCH_STAFF', 2);

-- ============================================
-- V3__create_action_config_tables.sql
-- ============================================

CREATE TABLE admin_action_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    action_code VARCHAR(50) NOT NULL UNIQUE,
    action_name VARCHAR(255) NOT NULL,
    rule_name VARCHAR(255) NOT NULL,
    requires_approval BOOLEAN DEFAULT TRUE,
    high_risk BOOLEAN DEFAULT FALSE,
    approval_timeout_hours INT DEFAULT 24,
    escalation_enabled BOOLEAN DEFAULT TRUE,
    description TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    
    INDEX idx_action_code (action_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE action_parameter_mapping (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    action_code VARCHAR(50) NOT NULL,
    param_key VARCHAR(100) NOT NULL,
    rule_field_name VARCHAR(100) NOT NULL,
    data_type VARCHAR(50),
    is_required BOOLEAN DEFAULT FALSE,
    
    FOREIGN KEY (action_code) REFERENCES admin_action_config(action_code) ON DELETE CASCADE,
    INDEX idx_action_code_param (action_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Insert action configurations
INSERT INTO admin_action_config (action_code, action_name, rule_name, requires_approval, high_risk, approval_timeout_hours, escalation_enabled, description, is_active) VALUES
('GIVE_WAIVER', 'Give Waiver', 'Admin Waiver Rules', TRUE, TRUE, 24, TRUE, 'Allows staff to give waivers on rental charges', TRUE),
('UPGRADE_CAR', 'Upgrade Car Without Charge', 'Admin Upgrade Rules', TRUE, TRUE, 12, TRUE, 'Allows upgrading vehicle to higher group without charge', TRUE),
('CANCEL_BOOKING', 'Cancel Booking', 'Admin Cancellation Rules', TRUE, FALSE, 12, FALSE, 'Cancel booking without penalty', TRUE),
('REFUND_PAYMENT', 'Process Refund', 'Admin Refund Rules', TRUE, TRUE, 24, TRUE, 'Process refund to customer', TRUE);

-- Insert parameter mappings
INSERT INTO action_parameter_mapping (action_code, param_key, rule_field_name, data_type, is_required) VALUES
('GIVE_WAIVER', 'percentage', 'waiverPercentage', 'NUMBER', TRUE),
('GIVE_WAIVER', 'rentalId', 'rentalId', 'STRING', TRUE),
('UPGRADE_CAR', 'fromGroup', 'fromGroup', 'STRING', TRUE),
('UPGRADE_CAR', 'toGroup', 'toGroup', 'STRING', TRUE),
('UPGRADE_CAR', 'upgradeType', 'upgradeType', 'STRING', FALSE),
('REFUND_PAYMENT', 'amount', 'refundAmount', 'NUMBER', TRUE),
('REFUND_PAYMENT', 'paymentId', 'paymentId', 'STRING', TRUE),
('CANCEL_BOOKING', 'bookingId', 'bookingId', 'STRING', TRUE),
('CANCEL_BOOKING', 'reason', 'cancellationReason', 'STRING', TRUE);

-- ============================================
-- V4__create_audit_log_table.sql
-- ============================================

CREATE TABLE audit_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id VARCHAR(100) NOT NULL,
    username VARCHAR(255) NOT NULL,
    user_role VARCHAR(50) NOT NULL,
    action VARCHAR(50) NOT NULL,
    resource VARCHAR(255) NOT NULL,
    details TEXT,
    branch_id VARCHAR(50),
    ip_address VARCHAR(45),
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL,
    status VARCHAR(20) NOT NULL,
    error_message TEXT,
    requires_review BOOLEAN DEFAULT FALSE,
    request_payload TEXT,
    
    INDEX idx_user_timestamp (user_id, timestamp),
    INDEX idx_action_timestamp (action, timestamp),
    INDEX idx_requires_review (requires_review),
    INDEX idx_branch_timestamp (branch_id, timestamp)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================
-- V5__create_employee_table.sql
-- ============================================

CREATE TABLE employee (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    successfactors_id VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(255) ,
    full_name VARCHAR(255) NOT NULL,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    department VARCHAR(255),
    title VARCHAR(255),
    manager_id BIGINT,
    level INT DEFAULT 0,
    hierarchy_path TEXT,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    FOREIGN KEY (manager_id) REFERENCES employee(id) ON DELETE SET NULL,
    
    INDEX idx_successfactors_id (successfactors_id),
    INDEX idx_email (email),
    INDEX idx_manager_id (manager_id),
    INDEX idx_department (department),
    INDEX idx_level (level),
    INDEX idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================
-- V6__add_employee_search_indexes.sql
-- ============================================

-- Full-text search index for employee names
ALTER TABLE employee ADD FULLTEXT INDEX idx_fulltext_name (full_name, first_name, last_name);

-- Composite index for common queries
CREATE INDEX idx_dept_level_active ON employee(department, level, is_active);

-- Index for hierarchy path queries
CREATE INDEX idx_hierarchy_path ON employee(hierarchy_path(255));

-- ============================================
-- V7__create_approval_history_table.sql
-- ============================================

CREATE TABLE approval_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    approval_request_id BIGINT NOT NULL,
    action VARCHAR(50) NOT NULL COMMENT 'CREATED, NOTIFIED, REMINDED, ESCALATED, APPROVED, REJECTED, EXPIRED',
    performed_by VARCHAR(100),
    performed_by_name VARCHAR(255),
    previous_approver_level VARCHAR(50),
    new_approver_level VARCHAR(50),
    comments TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    FOREIGN KEY (approval_request_id) REFERENCES approval_request(id) ON DELETE CASCADE,
    INDEX idx_request_id (approval_request_id),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================
-- V8__add_temporal_workflow_tracking.sql
-- ============================================

ALTER TABLE approval_request 
ADD COLUMN workflow_started_at TIMESTAMP,
ADD COLUMN workflow_completed_at TIMESTAMP,
ADD COLUMN workflow_status VARCHAR(50) DEFAULT 'PENDING',
ADD INDEX idx_workflow_status (workflow_status);

-- ============================================
-- V9__create_employee_audit_table.sql
-- ============================================

CREATE TABLE employee_audit (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    action VARCHAR(50) NOT NULL COMMENT 'CREATED, UPDATED, MANAGER_CHANGED, DEACTIVATED',
    changed_by VARCHAR(100),
    old_values JSON,
    new_values JSON,
    change_reason TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    
    INDEX idx_employee_id (employee_id),
    INDEX idx_created_at (created_at),
    INDEX idx_action (action)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ============================================
-- V10__add_performance_optimization_indexes.sql
-- ============================================

-- Optimize approval queries
CREATE INDEX idx_approval_branch_status_created 
ON approval_request(branch_id, status, created_at DESC);

-- Optimize notification queries
CREATE INDEX idx_notification_user_read 
ON approval_notification(notified_user_id, read_at, notification_sent_at DESC);

-- Optimize audit log queries
CREATE INDEX idx_audit_user_action_timestamp 
ON audit_log(user_id, action, timestamp DESC);

-- Optimize employee hierarchy queries
CREATE INDEX idx_employee_manager_active 
ON employee(manager_id, is_active, level);

-- ============================================
-- V11__create_system_config_table.sql
-- ============================================

CREATE TABLE system_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    config_key VARCHAR(100) NOT NULL UNIQUE,
    config_value TEXT NOT NULL,
    config_type VARCHAR(50) NOT NULL COMMENT 'STRING, NUMBER, BOOLEAN, JSON',
    description TEXT,
    is_editable BOOLEAN DEFAULT TRUE,
    updated_by VARCHAR(100),
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Insert default configurations
INSERT INTO system_config (config_key, config_value, config_type, description, is_editable) VALUES
('approval.default.timeout.hours', '24', 'NUMBER', 'Default approval timeout in hours', TRUE),
('approval.reminder.interval.hours', '4', 'NUMBER', 'Reminder interval in hours', TRUE),
('approval.escalation.interval.hours', '2', 'NUMBER', 'Escalation interval in hours', TRUE),
('approval.max.escalations', '3', 'NUMBER', 'Maximum number of escalations', TRUE),
('notification.enabled', 'true', 'BOOLEAN', 'Enable/disable notifications', TRUE),
('hierarchy.auto.assign.enabled', 'true', 'BOOLEAN', 'Enable automatic manager assignment', TRUE);

-- ============================================
-- V12__add_branch_configuration.sql
-- ============================================

CREATE TABLE branch (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    branch_code VARCHAR(50) NOT NULL UNIQUE,
    branch_name VARCHAR(255) NOT NULL,
    region VARCHAR(100),
    country VARCHAR(100),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    
    INDEX idx_branch_code (branch_code),
    INDEX idx_region (region),
    INDEX idx_is_active (is_active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Link employees to branches
ALTER TABLE employee 
ADD COLUMN branch_code VARCHAR(50),
ADD FOREIGN KEY (branch_code) REFERENCES branch(branch_code) ON DELETE SET NULL,
ADD INDEX idx_branch_code (branch_code);

-- ============================================
-- V13__add_approval_statistics_view.sql
-- ============================================

CREATE OR REPLACE VIEW v_approval_statistics AS
SELECT 
    DATE(created_at) as approval_date,
    request_type,
    status,
    COUNT(*) as request_count,
    AVG(TIMESTAMPDIFF(MINUTE, created_at, approved_at)) as avg_approval_time_minutes,
    COUNT(CASE WHEN approved_at IS NOT NULL THEN 1 END) as approved_count,
    COUNT(CASE WHEN status = 'REJECTED' THEN 1 END) as rejected_count,
    COUNT(CASE WHEN status = 'EXPIRED' THEN 1 END) as expired_count
FROM approval_request
GROUP BY DATE(created_at), request_type, status;

-- ============================================
-- V14__add_employee_hierarchy_view.sql
-- ============================================

CREATE OR REPLACE VIEW v_employee_hierarchy AS
SELECT 
    e.id,
    e.email,
    e.full_name,
    e.title,
    e.department,
    e.level,
    m.id as manager_id,
    m.full_name as manager_name,
    m.email as manager_email,
    m.title as manager_title,
    (SELECT COUNT(*) FROM employee WHERE manager_id = e.id AND is_active = TRUE) as direct_reports_count,
    e.is_active
FROM employee e
LEFT JOIN employee m ON e.manager_id = m.id
WHERE e.is_active = TRUE;

-- ============================================
-- V15__add_temporal_workflow_metadata.sql
-- ============================================

CREATE TABLE workflow_execution (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    workflow_id VARCHAR(255) NOT NULL UNIQUE,
    workflow_type VARCHAR(50) NOT NULL,
    approval_request_id BIGINT,
    status VARCHAR(50) NOT NULL,
    started_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP,
    current_step VARCHAR(100),
    escalation_level INT DEFAULT 0,
    retry_count INT DEFAULT 0,
    error_message TEXT,
    metadata JSON,
    
    FOREIGN KEY (approval_request_id) REFERENCES approval_request(id) ON DELETE CASCADE,
    INDEX idx_workflow_id (workflow_id),
    INDEX idx_status (status),
    INDEX idx_approval_request_id (approval_request_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;