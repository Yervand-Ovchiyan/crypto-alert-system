package com.ovchiyan.cryptoalert.alert;

import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import java.net.URI;
import java.util.List;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * The REST API for alert rules. Errors are turned into ProblemDetail by AlertExceptionHandler.
 * The @ApiResponse annotations only feed Swagger UI. They do not change what the endpoints do.
 */
@RestController
@RequestMapping("/alerts")
public class AlertController {

    private static final String PROBLEM_JSON = "application/problem+json";

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @PostMapping
    @ApiResponse(responseCode = "201", description = "Rule created in the ACTIVE state",
            content = @Content(schema = @Schema(implementation = AlertResponse.class)))
    @ApiResponse(responseCode = "400", description = "Unknown symbol or type, or threshold out of range",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<AlertResponse> create(@RequestBody CreateAlertRequest request) {
        AlertResponse created = alertService.createAlert(request);
        return ResponseEntity.created(URI.create("/alerts/" + created.id())).body(created);
    }

    @GetMapping
    @ApiResponse(responseCode = "200", description = "Every rule")
    public List<AlertResponse> list() {
        return alertService.listAlerts();
    }

    @GetMapping("/{id}")
    @ApiResponse(responseCode = "200", description = "The rule",
            content = @Content(schema = @Schema(implementation = AlertResponse.class)))
    @ApiResponse(responseCode = "404", description = "No rule with this id",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public AlertResponse get(@PathVariable long id) {
        return alertService.getAlert(id);
    }

    @DeleteMapping("/{id}")
    @ApiResponse(responseCode = "204", description = "Rule deleted")
    @ApiResponse(responseCode = "404", description = "No rule with this id",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public ResponseEntity<Void> delete(@PathVariable long id) {
        alertService.deleteAlert(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/rearm")
    @ApiResponse(responseCode = "200", description = "Rule is ACTIVE again",
            content = @Content(schema = @Schema(implementation = AlertResponse.class)))
    @ApiResponse(responseCode = "404", description = "No rule with this id",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Rule is already ACTIVE",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public AlertResponse rearm(@PathVariable long id) {
        return alertService.rearm(id);
    }

    @PostMapping("/{id}/snooze")
    @ApiResponse(responseCode = "200", description = "Rule is SNOOZED",
            content = @Content(schema = @Schema(implementation = AlertResponse.class)))
    @ApiResponse(responseCode = "400", description = "Minutes missing or not from 1 to 1440",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "404", description = "No rule with this id",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    @ApiResponse(responseCode = "409", description = "Rule is already SNOOZED",
            content = @Content(mediaType = PROBLEM_JSON, schema = @Schema(implementation = ProblemDetail.class)))
    public AlertResponse snooze(@PathVariable long id, @RequestParam int minutes) {
        return alertService.snooze(id, minutes);
    }
}
