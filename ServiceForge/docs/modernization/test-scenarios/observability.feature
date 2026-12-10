Feature: Observability
  As a DevOps engineer
  I want to monitor system health and performance
  So that I can detect and diagnose issues

  Background:
    Given E2 system is running with observability enabled

  Scenario: Metrics exposed for all endpoints
    When I request GET /actuator/prometheus
    Then the response status should be 200
    And metrics should include "http_server_requests_seconds_count"
    And metrics should include "http_server_requests_seconds_sum"
    And metrics should include endpoint labels

  Scenario: Traces include span IDs
    When I request GET /api/technicians
    Then the response headers should include "X-B3-TraceId"
    And the response headers should include "X-B3-SpanId"
    And the trace should be exported to Zipkin

  Scenario: Structured logs in JSON format
    When I request POST /api/jobs/1/reservations
    Then the log output should be valid JSON
    And the log should include "timestamp"
    And the log should include "level"
    And the log should include "message"
    And the log should include "traceId"

  Scenario: Actuator endpoints secured
    When I request GET /actuator/health without authentication
    Then the response status should be 200
    When I request GET /actuator/prometheus without authentication
    Then the response status should be 401
