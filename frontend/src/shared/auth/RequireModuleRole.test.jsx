// @vitest-environment jsdom
import { render, screen } from "@testing-library/react";
import { MemoryRouter } from "react-router-dom";
import { describe, expect, it } from "vitest";
import RequireModuleRole from "./RequireModuleRole";
import { AccessContext } from "./accessContext";

function renderWith(role) {
    const access = {
        enabled: true,
        user: { globalRole: "MEMBER", moduleAccess: { visitormanagement: { role, writes: true } } },
    };
    return render(
        <AccessContext.Provider value={access}>
            <MemoryRouter>
                <RequireModuleRole module="visitormanagement" roles={["RECEPTION", "MANAGER"]} home="/visitormanagement">
                    <p>Visitor directory</p>
                </RequireModuleRole>
            </MemoryRouter>
        </AccessContext.Provider>,
    );
}

describe("RequireModuleRole", () => {
    it("shows the screen to a role it names", () => {
        renderWith("RECEPTION");
        expect(screen.getByText("Visitor directory")).toBeInTheDocument();
    });

    it("tells another role, reaching the URL, that its role does not open the screen", () => {
        renderWith("GUIDE");
        expect(screen.queryByText("Visitor directory")).not.toBeInTheDocument();
        expect(screen.getByText("Access not authorized")).toBeInTheDocument();
        expect(screen.getByRole("button", { name: "Back to the module home" })).toBeInTheDocument();
    });
});
