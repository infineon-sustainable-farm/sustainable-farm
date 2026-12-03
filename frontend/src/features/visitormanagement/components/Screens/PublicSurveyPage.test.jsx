// @vitest-environment jsdom
import { fireEvent, render, screen, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { beforeEach, describe, expect, it, vi } from "vitest";
import PublicSurveyPage from "./PublicSurveyPage";
import { submitOnSiteFeedback } from "../../api/visitormanagementApi";

vi.mock("../../api/visitormanagementApi", () => ({
    submitOnSiteFeedback: vi.fn(),
}));

function renderPage() {
    const client = new QueryClient({ defaultOptions: { queries: { retry: false }, mutations: { retry: false } } });
    return render(
        <QueryClientProvider client={client}>
            <PublicSurveyPage />
        </QueryClientProvider>,
    );
}

describe("PublicSurveyPage", () => {
    beforeEach(() => {
        vi.mocked(submitOnSiteFeedback).mockResolvedValue({ id: 1, origin: "ON_SITE" });
    });

    it("sends the tablet answer to the public route, then offers a blank form to the next visitor", async () => {
        renderPage();

        fireEvent.change(screen.getByLabelText("Your name"), { target: { value: "Awa" } });
        fireEvent.click(screen.getByRole("radio", { name: "5 out of 5" }));
        for (const yes of screen.getAllByRole("button", { name: "Yes" })) fireEvent.click(yes);
        fireEvent.click(screen.getByRole("button", { name: "Submit feedback (tablet)" }));

        await waitFor(() => expect(submitOnSiteFeedback).toHaveBeenCalledTimes(1));
        expect(vi.mocked(submitOnSiteFeedback).mock.calls[0][0]).toMatchObject({ visitorName: "Awa", rating: 5 });
        expect(await screen.findByText("Thank you!")).toBeInTheDocument();

        fireEvent.click(screen.getByRole("button", { name: "Next visitor" }));
        expect(screen.getByLabelText("Your name")).toHaveValue("");
    });
});
