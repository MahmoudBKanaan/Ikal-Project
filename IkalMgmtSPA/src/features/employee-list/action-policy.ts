import { Permission } from "@shared/permissions/permission-catalogue";
export const employeeListActionPermissions = Object.freeze({
  openDetail: Permission.HrEmployeeSensitiveRead,
  addEmployee: Permission.HrEmployeeManage,
});

export function employeeListActions(input: {
  readonly permissions: ReadonlySet<string>;
  readonly employeeDetailRouteEnabled: boolean;
  readonly employeeFormRouteEnabled: boolean;
}) {
  return Object.freeze({
    mayOpenDetail:
      input.employeeDetailRouteEnabled &&
      input.permissions.has(employeeListActionPermissions.openDetail),
    mayAddEmployee:
      input.employeeFormRouteEnabled &&
      input.permissions.has(employeeListActionPermissions.addEmployee),
  });
}

export function employeeDetailPath(employeeId: string): string {
  if (
    !/^[0-9a-f]{8}-[0-9a-f]{4}-[1-5][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/iu.test(
      employeeId,
    )
  ) {
    throw new Error("Invalid employee ID");
  }
  return `/hr/employees/${employeeId}`;
}
