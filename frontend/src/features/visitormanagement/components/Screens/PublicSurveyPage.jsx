import { useState } from "react";
import { CheckCircle } from "lucide-react";
import { useTranslation } from "react-i18next";
import LanguageSwitcher from "../../../../app/LanguageSwitcher";
import { Card, EmptyState } from "../../../../shared/ui";
import { useSubmitOnSiteFeedback } from "../../hooks/useFeedback";
import TabletSurveyForm from "../Forms/TabletSurveyForm";

/**
 * The tablet survey at the end of a tour, open without an account (issue #117): the farm leaves a
 * tablet on this page at the wrap-up stop. It is the only screen of the application outside the
 * sign-in, and it only sends an on-site answer (POST /feedback/on-site). After an answer it thanks
 * the visitor and offers a blank form to the next one.
 */
export default function PublicSurveyPage() {
    const { t } = useTranslation("visitormanagement");
    const submitMutation = useSubmitOnSiteFeedback();
    const [formKey, setFormKey] = useState(0);
    const [sent, setSent] = useState(false);

    function nextVisitor() {
        submitMutation.reset();
        setSent(false);
        setFormKey((current) => current + 1);
    }

    return (
        <div className="flex min-h-dvh flex-col items-center bg-surface px-4 py-8">
            <div className="flex w-full max-w-2xl flex-col gap-6">
                <div className="flex items-center justify-between gap-3">
                    <div className="flex min-w-0 items-center gap-3">
                        <img src="/logo.webp" alt="" width="40" height="40" className="size-10 shrink-0 rounded-tile" />
                        <h1 className="truncate text-lg font-semibold text-text">{t("publicSurvey.title")}</h1>
                    </div>
                    <LanguageSwitcher tone="onSurface" className="w-36 shrink-0" />
                </div>
                <Card title={t("feedback.tabletTitle")} subtitle={t("publicSurvey.subtitle")}>
                    {sent ? (
                        <EmptyState
                            icon={CheckCircle}
                            title={t("publicSurvey.thanksTitle")}
                            message={t("publicSurvey.thanksMessage")}
                            actionLabel={t("publicSurvey.nextVisitor")}
                            onAction={nextVisitor}
                        />
                    ) : (
                        <TabletSurveyForm
                            key={formKey}
                            isSubmitting={submitMutation.isPending}
                            submitError={submitMutation.error?.message}
                            serverFieldErrors={submitMutation.error?.data?.fieldErrors}
                            onSubmit={(values) => submitMutation.mutate(values, { onSuccess: () => setSent(true) })}
                            onCancel={nextVisitor}
                        />
                    )}
                </Card>
            </div>
        </div>
    );
}
