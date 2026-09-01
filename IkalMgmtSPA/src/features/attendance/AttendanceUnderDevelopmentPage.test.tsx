import { render, screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { resolveRoute } from "../../routes/route-config";
import { AttendanceUnderDevelopmentPage } from "./AttendanceUnderDevelopmentPage";

describe("Attendance development placeholder", () => {
  it("marks attendance and shifts as under development without removing routes", () => {
    render(<AttendanceUnderDevelopmentPage locale="en" />);

    expect(screen.getByTestId("attendance-development-card")).toHaveTextContent(
      "Under Development",
    );
    expect(screen.getByText(/will be available soon/i)).toBeVisible();
    expect(resolveRoute("/hr/attendance")).toBe("attendance");
    expect(resolveRoute("/hr/attendance/shifts")).toBe("attendance-shifts");
  });
});
