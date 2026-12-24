-- Employee Leave Management System (ELMS) - Reference Seed Data
-- Note: The Spring Boot backend includes DataInitializer.java which automatically
-- seeds demo users (with verified BCrypt hashes), departments, leave types,
-- leave balances, holidays, and sample leave requests on first startup when the DB is empty.
--
-- Demo Login Accounts created automatically by DataInitializer.java:
--   Admin    : admin@elms.com    / Admin@123
--   Manager  : manager@elms.com  / Manager@123
--   Employee : john@elms.com     / Employee@123
--   Employee : priya@elms.com    / Employee@123
--
-- Below SQL seeds reference master data (departments, leave types, holidays)
-- safely using INSERT IGNORE so it can be run on a fresh schema.sql database.

USE employee_leave_db;

-- Departments
INSERT IGNORE INTO departments (name, description, active) VALUES
    ('Engineering', 'Software development and platform engineering', TRUE),
    ('Human Resources', 'People operations, hiring, and employee welfare', TRUE),
    ('Finance', 'Accounting, payroll, and budgeting', TRUE);

-- Configurable Leave Types (Section 3.4 of Blueprint)
INSERT IGNORE INTO leave_types (code, name, description, annual_entitlement, paid, active) VALUES
    ('CL',  'Casual Leave',       'Personal matters or short absences',                 12, TRUE,  TRUE),
    ('SL',  'Sick Leave',         'Illness or medical rest',                            10, TRUE,  TRUE),
    ('EL',  'Earned Leave',       'Leave accrued through service',                      15, TRUE,  TRUE),
    ('PL',  'Paid Leave',         'Approved absence with pay',                          10, TRUE,  TRUE),
    ('LWP', 'Leave Without Pay',  'Unpaid absence tracked separately (no balance cap)',  0, FALSE, TRUE);

-- Sample 2026 Company Holidays
INSERT IGNORE INTO holidays (holiday_date, name, region_or_location) VALUES
    ('2026-01-01', 'New Year''s Day',         'All Locations'),
    ('2026-01-26', 'Republic Day',            'India'),
    ('2026-03-04', 'Holi',                    'India'),
    ('2026-05-01', 'Labor Day',               'All Locations'),
    ('2026-08-15', 'Independence Day',        'India'),
    ('2026-10-02', 'Gandhi Jayanti',          'India'),
    ('2026-11-08', 'Diwali',                  'India'),
    ('2026-12-25', 'Christmas Day',           'All Locations');
