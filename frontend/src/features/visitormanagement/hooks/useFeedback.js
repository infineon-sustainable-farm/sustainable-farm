import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
    fetchFeedback,
    fetchSurveys,
    routeFeedback,
    sendSurvey,
    submitFeedback,
    submitOnSiteFeedback,
} from "../api/visitormanagementApi";

const FEEDBACK_KEY = ["visitormanagement", "feedback"];
const SURVEYS_KEY = ["visitormanagement", "surveys"];

/**
 * The feedback responses. Filters are exclusive on the backend: a visitor, or
 * a complete date range, otherwise the paginated list. The select normalises
 * the array and Page shapes to one list.
 */
export function useFeedbackList(filters = {}) {
    const { visitorId = "", from = "", to = "" } = filters;
    const query = visitorId
        ? { visitorId }
        : from && to
          ? { from, to }
          : { page: 0, size: 100 };
    return useQuery({
        queryKey: [...FEEDBACK_KEY, query],
        queryFn: () => fetchFeedback(query),
        select: (data) => (Array.isArray(data) ? data : data.content),
    });
}

/**
 * The post-visit surveys. A status filter switches the API to a plain array;
 * the select normalises both shapes to a list.
 */
export function useSurveys(filters = {}) {
    const { status = "" } = filters;
    const query = status ? { status } : { page: 0, size: 100 };
    return useQuery({
        queryKey: [...SURVEYS_KEY, query],
        queryFn: () => fetchSurveys(query),
        select: (data) => (Array.isArray(data) ? data : data.content),
    });
}

function useInvalidateFeedback() {
    const queryClient = useQueryClient();
    return () => {
        queryClient.invalidateQueries({ queryKey: FEEDBACK_KEY });
        queryClient.invalidateQueries({ queryKey: SURVEYS_KEY });
    };
}

/** Submits an on-site response; it moves the summary and the survey list. */
export function useSubmitFeedback() {
    const invalidate = useInvalidateFeedback();
    return useMutation({
        mutationFn: submitFeedback,
        onSettled: invalidate,
    });
}

/** The tablet survey of the public page, sent without an account; nothing is cached to refresh. */
export function useSubmitOnSiteFeedback() {
    return useMutation({ mutationFn: submitOnSiteFeedback });
}

/** Sends a survey; only the survey list changes. */
export function useSendSurvey() {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: sendSurvey,
        onSettled: () =>
            queryClient.invalidateQueries({ queryKey: SURVEYS_KEY }),
    });
}

/** Routes a response; only the response list changes. */
export function useRouteFeedback() {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: ({ id, data }) => routeFeedback(id, data),
        onSettled: () =>
            queryClient.invalidateQueries({ queryKey: FEEDBACK_KEY }),
    });
}