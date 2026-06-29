# HR, Attendance, Payroll Modules

## Purpose

Manage employees, contracts, biometric attendance ingestion, salary profiles, payroll runs, advances, commissions, end-of-service calculations, and payslips.

## Main Entities

- Employee
- Contract
- AttendanceDevice
- RawAttendanceEvent
- AttendanceLog
- SalaryProfile
- PayrollRun
- Commission
- AdvancePayment
- EndOfServiceCalculation
- Payslip

## Access Policy

HR and payroll data require legal entity and brand scope. Salary and personal data require field-level access.

## Rules

Payroll locks after approval and must produce accounting postings.
