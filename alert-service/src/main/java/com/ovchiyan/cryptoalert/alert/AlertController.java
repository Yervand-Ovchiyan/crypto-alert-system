package com.ovchiyan.cryptoalert.alert;

import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** The REST API for alert rules. Errors are turned into ProblemDetail by AlertExceptionHandler. */
@RestController
@RequestMapping("/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    @PostMapping
    public ResponseEntity<AlertResponse> create(@RequestBody CreateAlertRequest request) {
        AlertResponse created = alertService.createAlert(request);
        return ResponseEntity.created(URI.create("/alerts/" + created.id())).body(created);
    }

    @GetMapping
    public List<AlertResponse> list() {
        return alertService.listAlerts();
    }

    @GetMapping("/{id}")
    public AlertResponse get(@PathVariable long id) {
        return alertService.getAlert(id);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        alertService.deleteAlert(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/rearm")
    public AlertResponse rearm(@PathVariable long id) {
        return alertService.rearm(id);
    }

    @PostMapping("/{id}/snooze")
    public AlertResponse snooze(@PathVariable long id, @RequestParam int minutes) {
        return alertService.snooze(id, minutes);
    }
}
