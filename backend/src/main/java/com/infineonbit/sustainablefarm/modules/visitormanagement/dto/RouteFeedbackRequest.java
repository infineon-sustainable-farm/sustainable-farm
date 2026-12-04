package com.infineonbit.sustainablefarm.modules.visitormanagement.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request to route a feedback response to the person in charge of the follow-up: the response is
 * emailed to this address, which is then shown in the "Routed to" column. An address rather than
 * a module or a user id, because Visitor Management must not be coupled to the other modules.
 */
public class RouteFeedbackRequest {

    @NotBlank(message = "routedTo is required")
    @Email(message = "routedTo must be an email address")
    @Size(max = 254, message = "routedTo must be at most 254 characters")
    private String routedTo;

    public String getRoutedTo() {
        return routedTo;
    }

    public void setRoutedTo(String routedTo) {
        this.routedTo = routedTo;
    }
}
