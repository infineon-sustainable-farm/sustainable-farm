import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import {
    createVisitor,
    deleteVisitor,
    fetchVisitors,
    updateVisitor,
} from "../api/visitormanagementApi";

/*
 * Shared with the registration, safety and feedback screens: one key means a
 * visitor created or edited anywhere refreshes every visitor list.
 */
const VISITORS_KEY = ["visitormanagement", "visitors"];

/**
 * Every visitor, used by the directory and the visitor selectors. `enabled: false` for a role that
 * may not read the directory (a guide), so the screen does not ask for what the API refuses.
 */
export function useVisitors(enabled = true) {
    return useQuery({
        queryKey: VISITORS_KEY,
        queryFn: fetchVisitors,
        enabled,
    });
}

export function useCreateVisitor() {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: createVisitor,
        onSettled: () =>
            queryClient.invalidateQueries({ queryKey: VISITORS_KEY }),
    });
}

export function useUpdateVisitor() {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: ({ id, visitor }) => updateVisitor(id, visitor),
        onSettled: () => {
            queryClient.invalidateQueries({ queryKey: VISITORS_KEY });
            queryClient.invalidateQueries({ queryKey: ["visitormanagement", "registrations"] });
        },
    });
}

export function useDeleteVisitor() {
    const queryClient = useQueryClient();
    return useMutation({
        mutationFn: deleteVisitor,
        onSettled: () => {
            queryClient.invalidateQueries({ queryKey: VISITORS_KEY });
            queryClient.invalidateQueries({ queryKey: ["visitormanagement", "registrations"] });
        },
    });
}