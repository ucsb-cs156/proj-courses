import { fireEvent, render, screen } from "@testing-library/react";
import Footer from "main/components/Nav/Footer";
import { systemInfoFixtures } from "fixtures/systemInfoFixtures";

// These two tests cover the two ways of closing the feedback dialog that
// Footer.test.jsx does not. They are in their own file because several open
// pull requests edit the end of Footer.test.jsx; once those are merged, these
// tests can move there, or go if they repeat what those add.
describe("Footer feedback modal tests", () => {
  test("Feedback modal closes when the X in its header is clicked", () => {
    const systemInfo = systemInfoFixtures.withFeedbackUrl;

    render(<Footer systemInfo={systemInfo} />);

    fireEvent.click(screen.getByTestId("footer-feedback-button"));
    expect(screen.getByTestId("footer-feedback-modal-link")).toBeVisible();

    fireEvent.click(screen.getByLabelText("Close"));

    expect(
      screen.queryByTestId("footer-feedback-modal-link"),
    ).not.toBeInTheDocument();
  });

  test("Feedback modal closes when the link to the feedback form is clicked", () => {
    const systemInfo = systemInfoFixtures.withFeedbackUrl;

    render(<Footer systemInfo={systemInfo} />);

    fireEvent.click(screen.getByTestId("footer-feedback-button"));
    expect(screen.getByTestId("footer-feedback-modal-link")).toBeVisible();

    fireEvent.click(screen.getByTestId("footer-feedback-modal-link"));

    expect(
      screen.queryByTestId("footer-feedback-modal-link"),
    ).not.toBeInTheDocument();
  });
});
