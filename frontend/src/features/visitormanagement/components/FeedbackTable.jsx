import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Button, Input, Table } from "../../../shared/ui";
import { useVisitorFormat } from "../utils/format";
import RatingValue from "./RatingValue";

const MAX_EMAIL_LENGTH = 254;
// Same shape the backend checks (@Email): something@domain.
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+$/;

/**
 * The "Routed to" cell: the address the response was emailed to, once routed; until then a
 * "route" button reveals an email field and "send". The response is emailed to the person in
 * charge of the follow-up; the form stays open with the error when the email could not be sent.
 */
function RouteCell({ feedback, isRouting, routeError, onRoute }) {
    const { t } = useTranslation("visitormanagement");
    const [editing, setEditing] = useState(false);
    const [routedTo, setRoutedTo] = useState("");
    const [fieldError, setFieldError] = useState(null);

    if (feedback.routedTo) {
        return <span>{feedback.routedTo}</span>;
    }

    if (!editing) {
        return (
            <Button size="sm" variant="secondary" disabled={isRouting} onClick={() => setEditing(true)}>
                {t("feedback.route.open")}
            </Button>
        );
    }

    function handleSubmit(event) {
        event.preventDefault();
        const value = routedTo.trim();
        if (!value) {
            setFieldError(t("feedback.route.required"));
            return;
        }
        if (value.length > MAX_EMAIL_LENGTH) {
            setFieldError(t("feedback.route.tooLong", { max: MAX_EMAIL_LENGTH }));
            return;
        }
        if (!EMAIL_PATTERN.test(value)) {
            setFieldError(t("feedback.route.invalid"));
            return;
        }
        setFieldError(null);
        onRoute(feedback.id, { routedTo: value }, { onSuccess: () => setEditing(false) });
    }

    const error = fieldError ?? routeError;

    return (
        <form onSubmit={handleSubmit} noValidate className="flex flex-col gap-1">
            <div className="flex items-center gap-2">
                <Input
                    type="email"
                    autoComplete="email"
                    value={routedTo}
                    onChange={(event) => setRoutedTo(event.target.value)}
                    aria-label={t("feedback.route.teamLabel")}
                    placeholder={t("feedback.route.placeholder")}
                    aria-invalid={error ? true : undefined}
                    className="w-56"
                />
                <Button size="sm" type="submit" disabled={isRouting}>
                    {t("feedback.route.save")}
                </Button>
                <Button
                    size="sm"
                    variant="secondary"
                    disabled={isRouting}
                    onClick={() => {
                        setEditing(false);
                        setFieldError(null);
                    }}
                >
                    {t("feedback.route.cancel")}
                </Button>
            </div>
            {error && (
                <span role="alert" className="text-xs text-error-fg">
                    {error}
                </span>
            )}
        </form>
    );
}

/** The feedback responses, each one routable by email to the person in charge of the follow-up. */
export default function FeedbackTable({ feedback, routingId, routeError, onRoute }) {
    const { t } = useTranslation("visitormanagement");
    const format = useVisitorFormat();

    const columns = [
        { key: "visitor", header: t("feedback.columns.visitor"), cell: (row) => row.visitorName ?? format.none },
        {
            key: "date",
            header: t("feedback.columns.date"),
            className: "whitespace-nowrap",
            cell: (row) => format.dateTime(row.submittedAt),
        },
        { key: "rating", header: t("feedback.columns.rating"), cell: (row) => <RatingValue value={row.rating} /> },
        {
            key: "comment",
            header: t("feedback.columns.comment"),
            className: "max-w-xs",
            cell: (row) => row.comment ?? format.none,
        },
        {
            key: "routedTo",
            header: t("feedback.columns.routedTo"),
            cell: (row) => (
                <RouteCell
                    feedback={row}
                    isRouting={routingId === row.id}
                    routeError={routeError?.id === row.id ? routeError.message : null}
                    onRoute={onRoute}
                />
            ),
        },
    ];

    return (
        <Table
            caption={t("feedback.responsesTitle")}
            columns={columns}
            rows={feedback}
            emptyMessage={t("feedback.responsesEmpty")}
        />
    );
}
