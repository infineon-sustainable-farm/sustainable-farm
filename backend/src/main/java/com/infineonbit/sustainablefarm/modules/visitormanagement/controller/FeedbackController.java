package com.infineonbit.sustainablefarm.modules.visitormanagement.controller;

import com.infineonbit.sustainablefarm.core.security.PublicEndpoint;
import com.infineonbit.sustainablefarm.core.security.RequiresModuleRole;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.FeedbackRequest;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.FeedbackResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.FeedbackSummaryResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.RouteFeedbackRequest;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.SurveyRequest;
import com.infineonbit.sustainablefarm.modules.visitormanagement.dto.SurveyResponse;
import com.infineonbit.sustainablefarm.modules.visitormanagement.entity.SurveyStatus;
import com.infineonbit.sustainablefarm.modules.visitormanagement.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MANAGER;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.MODULE;
import static com.infineonbit.sustainablefarm.modules.visitormanagement.config.VisitorManagementRoleCatalog.RECEPTION;

@RestController
@RequestMapping("/api/visitor-management")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @GetMapping("/feedback")
    public Object list(@RequestParam(required = false) Long visitorId,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
                       @RequestParam(required = false) Integer page,
                       @RequestParam(required = false) Integer size) {
        if (page != null && visitorId == null && from == null && to == null) {
            return feedbackService.listFeedback(page, size == null ? 20 : size);
        }
        return feedbackService.listFeedback(visitorId, from, to);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @GetMapping("/feedback/summary")
    public FeedbackSummaryResponse summary(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to) {
        return feedbackService.summary(from, to);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PostMapping("/feedback")
    public ResponseEntity<FeedbackResponse> submit(@Valid @RequestBody FeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.submitFeedback(request));
    }

    /**
     * The tablet survey at the end of a tour, open without an account: the only public route of the
     * module. The answer is always an on-site one (channel ON_SITE): a link to a visitor or to a
     * sent survey is ignored, so an anonymous caller cannot write on someone else's record.
     */
    @PublicEndpoint
    @PostMapping("/feedback/on-site")
    public ResponseEntity<FeedbackResponse> submitOnSite(@Valid @RequestBody FeedbackRequest request) {
        request.setVisitorId(null);
        request.setSurveyId(null);
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.submitFeedback(request));
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PatchMapping("/feedback/{id}/route")
    public FeedbackResponse route(@PathVariable Long id, @Valid @RequestBody RouteFeedbackRequest request) {
        return feedbackService.routeFeedback(id, request);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @GetMapping("/surveys")
    public Object surveys(@RequestParam(required = false) Long visitorId,
                          @RequestParam(required = false) SurveyStatus status,
                          @RequestParam(required = false) Integer page,
                          @RequestParam(required = false) Integer size) {
        if (page != null && visitorId == null && status == null) {
            return feedbackService.listSurveys(page, size == null ? 20 : size);
        }
        return feedbackService.listSurveys(visitorId, status);
    }

    @RequiresModuleRole(module = MODULE, value = {RECEPTION, MANAGER})
    @PostMapping("/surveys")
    public ResponseEntity<SurveyResponse> send(@Valid @RequestBody SurveyRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feedbackService.sendSurvey(request));
    }
}