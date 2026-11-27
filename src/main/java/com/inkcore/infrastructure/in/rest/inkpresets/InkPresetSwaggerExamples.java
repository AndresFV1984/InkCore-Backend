package com.inkcore.infrastructure.in.rest.inkpresets;

final class InkPresetSwaggerExamples {

    static final String PRESS_PROFILE_ID = "ink-press-gto52-seed";
    static final String PAPER_PROFILE_ID = "ink-paper-gto52-coated-seed";
    static final String JOB_ID = "ink-preset-job-demo-001";
    static final String MACHINE_ID = "machine-seed-impresion-preajuste-001";
    static final String PRODUCTION_ORDER_ID = "po-seed-001";

    static final String PRESS_PROFILE_BODY = """
            {
              "name": "Heidelberg GTO VP 52",
              "machineId": "machine-seed-impresion-preajuste-001",
              "zones": 16,
              "usableWidthMm": 520,
              "gripperMarginMm": 0,
              "sideMarginMm": 0,
              "rotationDegrees": 0,
              "reverseZoneOrder": false,
              "panelScaleMin": 2,
              "panelScaleMax": 16
            }
            """;

    static final String PAPER_PROFILE_BODY = """
            {
              "inkPressProfileId": "ink-press-gto52-seed",
              "paper": "Couché 150 g",
              "ink": "Offset estándar"
            }
            """;

    static final String FEEDBACK_BODY = """
            {
              "finalValues": {
                "C": [2, 4, 6, 8, 10, 12, 14, 12, 10, 8, 6, 4, 3, 2, 2, 2],
                "M": [2, 3, 5, 7, 9, 11, 13, 11, 9, 7, 5, 4, 3, 2, 2, 2],
                "Y": [2, 3, 4, 6, 8, 10, 12, 10, 8, 6, 5, 4, 3, 2, 2, 2],
                "K": [2, 2, 3, 4, 5, 6, 7, 6, 5, 4, 3, 3, 2, 2, 2, 2]
              },
              "measuredDensities": {
                "C": 1.45,
                "M": 1.40,
                "Y": 1.00,
                "K": 1.70
              },
              "notes": "Ajuste de arranque GTO VP 52",
              "learn": false
            }
            """;

    static final String PRESS_PROFILE_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-13T17:00:00Z",
              "data": {
                "id": "ink-press-gto52-seed",
                "companyId": "company-seed-001",
                "machineId": "machine-seed-impresion-preajuste-001",
                "name": "Heidelberg GTO VP 52",
                "zones": 16,
                "usableWidthMm": 520,
                "gripperMarginMm": 0,
                "sideMarginMm": 0,
                "rotationDegrees": 0,
                "reverseZoneOrder": false,
                "unitColorOrder": ["C", "M", "Y", "K"],
                "panelScaleMin": 2,
                "panelScaleMax": 16,
                "active": true,
                "createdAt": "2026-11-13T17:00:00Z"
              }
            }
            """;

    static final String PRESS_PROFILE_LIST = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-13T17:00:00Z",
              "data": [
                {
                  "id": "ink-press-gto52-seed",
                  "companyId": "company-seed-001",
                  "machineId": "machine-seed-impresion-preajuste-001",
                  "name": "Heidelberg GTO VP 52",
                  "zones": 16,
                  "usableWidthMm": 520,
                  "gripperMarginMm": 0,
                  "sideMarginMm": 0,
                  "rotationDegrees": 0,
                  "reverseZoneOrder": false,
                  "unitColorOrder": ["C", "M", "Y", "K"],
                  "panelScaleMin": 2,
                  "panelScaleMax": 16,
                  "active": true,
                  "createdAt": "2026-11-13T17:00:00Z"
                }
              ]
            }
            """;

    static final String PAPER_PROFILE_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-13T17:00:00Z",
              "data": {
                "id": "ink-paper-gto52-coated-seed",
                "companyId": "company-seed-001",
                "inkPressProfileId": "ink-press-gto52-seed",
                "paper": "Couché 150 g",
                "ink": "Offset estándar",
                "active": true,
                "createdAt": "2026-11-13T17:00:00Z"
              }
            }
            """;

    static final String PAPER_PROFILE_LIST = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-13T17:00:00Z",
              "data": [
                {
                  "id": "ink-paper-gto52-coated-seed",
                  "companyId": "company-seed-001",
                  "inkPressProfileId": "ink-press-gto52-seed",
                  "paper": "Couché 150 g",
                  "ink": "Offset estándar",
                  "active": true,
                  "createdAt": "2026-11-13T17:00:00Z"
                }
              ]
            }
            """;

    static final String CURVES_LIST = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-13T17:00:00Z",
              "data": [
                {
                  "id": "ink-curve-gto52-C",
                  "inkPaperProfileId": "ink-paper-gto52-coated-seed",
                  "channel": "C",
                  "points": [
                    {"coverage01": 0, "openingPercent": 0},
                    {"coverage01": 1, "openingPercent": 100}
                  ],
                  "baseValue": 0,
                  "version": 1,
                  "createdAt": "2026-11-13T17:00:00Z"
                }
              ]
            }
            """;

    static final String JOB_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-13T17:00:00Z",
              "data": {
                "id": "ink-preset-job-demo-001",
                "companyId": "company-seed-001",
                "productionOrderId": "po-seed-001",
                "colorPlanchaId": "plate-cyan-001",
                "jobName": "Cubierta 4/0 GTO",
                "fileName": "cubierta-1bit.tif",
                "sourceKind": "ONE_BIT_TIFF",
                "page": 1,
                "inkPressProfileId": "ink-press-gto52-seed",
                "inkPaperProfileId": "ink-paper-gto52-coated-seed",
                "calibrated": false,
                "coverageJson": {
                  "C": [0.12, 0.25, 0.40]
                },
                "keyValuesJson": {
                  "C": [2, 4, 6]
                },
                "warningsJson": [],
                "previewObjectKey": null,
                "createdBy": "user-seed-admin-001",
                "createdAt": "2026-11-13T17:00:00Z",
                "adjustedBy": null,
                "adjustedAt": null
              }
            }
            """;

    static final String JOB_LIST = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-13T17:00:00Z",
              "data": [
                {
                  "id": "ink-preset-job-demo-001",
                  "companyId": "company-seed-001",
                  "productionOrderId": "po-seed-001",
                  "colorPlanchaId": "plate-cyan-001",
                  "jobName": "Cubierta 4/0 GTO",
                  "fileName": "cubierta-1bit.tif",
                  "sourceKind": "ONE_BIT_TIFF",
                  "page": 1,
                  "inkPressProfileId": "ink-press-gto52-seed",
                  "inkPaperProfileId": "ink-paper-gto52-coated-seed",
                  "calibrated": false,
                  "coverageJson": {},
                  "keyValuesJson": {},
                  "warningsJson": [],
                  "previewObjectKey": null,
                  "createdBy": "user-seed-admin-001",
                  "createdAt": "2026-11-13T17:00:00Z",
                  "adjustedBy": null,
                  "adjustedAt": null
                }
              ]
            }
            """;

    static final String FEEDBACK_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-13T17:05:00Z",
              "data": {
                "id": "ink-preset-feedback-demo-001",
                "inkPresetJobId": "ink-preset-job-demo-001",
                "finalValuesJson": {
                  "C": [2, 4, 6, 8, 10, 12, 14, 12, 10, 8, 6, 4, 3, 2, 2, 2]
                },
                "measuredDensitiesJson": {
                  "C": 1.45
                },
                "notes": "Ajuste de arranque GTO VP 52",
                "createdBy": "user-seed-admin-001",
                "createdAt": "2026-11-13T17:05:00Z"
              }
            }
            """;

    static final String FEEDBACK_LIST = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-13T17:05:00Z",
              "data": [
                {
                  "id": "ink-preset-feedback-demo-001",
                  "inkPresetJobId": "ink-preset-job-demo-001",
                  "finalValuesJson": {
                    "C": [2, 4, 6, 8, 10, 12, 14, 12, 10, 8, 6, 4, 3, 2, 2, 2]
                  },
                  "measuredDensitiesJson": {
                    "C": 1.45
                  },
                  "notes": "Ajuste de arranque GTO VP 52",
                  "createdBy": "user-seed-admin-001",
                  "createdAt": "2026-11-13T17:05:00Z"
                }
              ]
            }
            """;

    private InkPresetSwaggerExamples() {
    }
}
