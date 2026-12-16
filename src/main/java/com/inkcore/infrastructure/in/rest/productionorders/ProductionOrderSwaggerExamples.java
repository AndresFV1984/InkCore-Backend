package com.inkcore.infrastructure.in.rest.productionorders;

/**
 * Ejemplos OpenAPI reutilizados por {@link ProductionOrderController}.
 */
final class ProductionOrderSwaggerExamples {

    static final String ORDER_ID = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";

    static final String SUCCESS_CREATED = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 201,
                "code": "CREATED",
                "description": "Production order created"
              },
              "timestamp": "2026-08-15T17:00:00Z",
              "data": {
                "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "companyId": "company-seed-001",
                "orderNumber": "OP-42",
                "customerOrderId": null,
                "odpNumber": null,
                "abonosNumber": null,
                "version": 0,
                "clientId": "client-seed-001",
                "workName": "Brochure corporativo",
                "sellerId": null,
                "orderDate": "2026-08-15",
                "requestedQuantity": 1000,
                "totalToCharge": null,
                "negotiatedAdditionsTotal": 0.00,
                "amountToCollect": null,
                "proposalQuantity1": null,
                "proposalQuantity2": null,
                "specificationsCompletedAt": "2026-08-15T17:00:00",
                "status": "PENDING",
                "priorityRank": 1,
                "state": true,
                "estimatesFrozenAt": null,
                "plates": [],
                "paperRows": [],
                "prints": [],
                "postpressRecords": [],
                "operators": [],
                "stageDiscounts": [],
                "outsourcedStages": [],
                "machineUsages": [],
                "outsourcedItemUsages": [],
                "plannedCutMakereadyQuantity": 0.00,
                "plannedOperationalMakereadyQuantity": 0.00
              }
            }
            """;

    static final String SUCCESS_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-08-15T17:00:00Z",
              "data": {
                "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "companyId": "company-seed-001",
                "orderNumber": "OP-42",
                "customerOrderId": "c0a80163-7b2e-4f1a-9c3d-2e5f6a7b8c9d",
                "odpNumber": "ODP-7",
                "abonosNumber": "ABN-7",
                "version": 5,
                "clientId": "client-seed-001",
                "workName": "Flyer",
                "requestedQuantity": 1000,
                "totalToCharge": 1500000.00,
                "negotiatedAdditionsTotal": 180000.00,
                "amountToCollect": 1680000.00,
                "cantidadDisponible": 500,
                "cuttingCompletedAt": "2026-08-15T17:10:00",
                "printingCompletedAt": "2026-08-15T17:20:00",
                "finishedProductsCompletedAt": "2026-08-15T17:30:00",
                "finishingProcessesCompletedAt": "2026-08-15T17:40:00",
                "status": "IN_PROGRESS",
                "priorityRank": 1,
                "state": true,
                "estimatesFrozenAt": "2026-08-15T17:05:00",
                "plates": [
                  {
                    "productionOrderPlateId": "plate-srv-1",
                    "plateTypeId": "plate-type-seed-001",
                    "colors": "4 COLORES",
                    "quantity": 1000,
                    "sheetWidthCm": 33.3,
                    "sheetHeightCm": 48.3
                  }
                ],
                "paperRows": [
                  {
                    "productionOrderPaperRowId": "pr-1",
                    "plateId": "plate-srv-1",
                    "cutRowKey": "plate-srv-1",
                    "paperId": "paper-seed-001",
                    "supplierId": "supplier-seed-001",
                    "paperName": "Bond 75g",
                    "paperSize": "70x100 cm",
                    "sheetValue": 1500.00,
                    "packageUnit": 500,
                    "isCoated": false,
                    "freightPerSheetSnapshot": 0.00,
                    "priceDateSnapshot": "2026-08-04",
                    "priceRule": "PREFERRED",
                    "piecesPerSheetSnapshot": 4,
                    "netSheets": 250.00,
                    "wasteSheets": 5.00,
                    "totalSheets": 255.00,
                    "costPerPiece": 375.00,
                    "isCoatedSnapshot": false,
                    "cutLayoutId": "cut-layout-seed-001",
                    "cutLayoutName": "2x2",
                    "cutLayoutSize": "35x50 cm",
                    "piecesPerSheet": 4,
                    "cutValue": 50.00,
                    "clientSuppliesPaper": false,
                    "isPaperCut": false,
                    "calculatedSheetsCount": 255,
                    "totalPaperValue": 382500.00,
                    "totalCutValue": 0.00,
                    "plannedWastePercentage": 2.00,
                    "paperRemnantId": "paper-remnant-seed-001",
                    "remnantQuantityUsed": 12.00,
                    "plantSheetCost": 420.00,
                    "totalPlantPaperValue": 107100.00
                  }
                ],
                "prints": [
                  {
                    "productionOrderPrintId": "print-1",
                    "plateId": "plate-srv-1",
                    "completed": true,
                    "entries": [],
                    "inkEstimation": { "entries": [] }
                  }
                ],
                "postpressRecords": [
                  {
                    "productionOrderPostpressRecordId": "pp-term-1",
                    "plateId": "plate-srv-1",
                    "type": "FINISHED_PRODUCT",
                    "completed": true,
                    "lines": []
                  },
                  {
                    "productionOrderPostpressRecordId": "pp-acab-1",
                    "plateId": "plate-srv-1",
                    "type": "FINISHING_PROCESS",
                    "completed": true,
                    "lines": []
                  }
                ],
                "operators": [],
                "stageDiscounts": [],
                "outsourcedStages": [],
                "plannedCutMakereadyQuantity": 400.00,
                "plannedOperationalMakereadyQuantity": 400.00
              }
            }
            """;

    static final String SUCCESS_LIST = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-08-15T17:00:00Z",
              "data": {
                "content": [
                  {
                    "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                    "companyId": "company-seed-001",
                    "orderNumber": "OP-42",
                    "customerOrderId": "c0a80163-7b2e-4f1a-9c3d-2e5f6a7b8c9d",
                    "odpNumber": "ODP-7",
                    "abonosNumber": "ABN-7",
                    "version": 1,
                    "clientId": "client-seed-001",
                    "workName": "Brochure corporativo",
                    "orderDate": "2026-08-15",
                    "requestedQuantity": 1000,
                    "totalToCharge": 1500000.00,
                    "negotiatedAdditionsTotal": 180000.00,
                    "amountToCollect": 1680000.00,
                    "cantidadDisponible": 500,
                    "status": "IN_PROGRESS",
                    "priorityRank": 1,
                    "state": true,
                    "prepress": {
                      "designName": "Diseño brochure 2026",
                      "existingDesignOrderId": null
                    },
                    "operators": [
                      {
                        "stage": "PREPRESS",
                        "userId": "operator-seed-001",
                        "roleCode": "OPERADOR"
                      }
                    ],
                    "outsourcedStages": [
                      {
                        "stage": "FINISHED_PRODUCTS",
                        "enabled": true,
                        "vendorCost": 200000.00,
                        "markupPercent": 50.00,
                        "sellPrice": 300000.00,
                        "supplierName": "Acabados XYZ",
                        "quantity": 1000,
                        "fulfillmentStatus": "PENDING"
                      }
                    ]
                  }
                ],
                "page": 0,
                "size": 20,
                "totalElements": 1,
                "totalPages": 1,
                "hasNext": false
              }
            }
            """;

    static final String REGISTER_BODY = """
            {
              "clientId": "client-seed-001",
              "workName": "Brochure corporativo",
              "sellerId": null,
              "orderDate": "2026-08-15",
              "requestedQuantity": 1000,
              "proposalQuantity1": 1500,
              "proposalQuantity2": 2000,
              "operatorUserId": null
            }
            """;

    static final String SPECIFICATIONS_BODY = """
            {
              "version": 0,
              "clientId": "client-seed-001",
              "workName": "Brochure corporativo actualizado",
              "sellerId": "seller-seed-001",
              "orderDate": "2026-08-15",
              "requestedQuantity": 1200,
              "proposalQuantity1": 1500,
              "proposalQuantity2": 2000,
              "operators": [
                { "stage": "PREPRESS", "userId": "operator-seed-001" },
                { "stage": "PRINTING", "userId": "operator-seed-002" },
                { "stage": "FINISHING_PROCESSES", "userId": "operator-seed-003" }
              ]
            }
            """;

    static final String PREPRESS_BODY = """
            {
              "version": 1,
              "isNewDesign": true,
              "designName": "Diseño brochure 2026",
              "existingDesignOrderId": null,
              "hasDesignCost": false,
              "designCost": null,
              "clientSuppliesPlates": false,
              "clientPlateType": null,
              "assemblyPriceId": "assembly-price-seed-001",
              "dieCutLine": false,
              "uvReserve": false,
              "stamping": false,
              "embossing": false,
              "prepressDiscountType": "%",
              "prepressDiscountValue": 0,
              "completed": true,
              "operatorUserId": null,
              "machineUsages": [
                {
                  "machineId": "machine-seed-preprensa-001",
                  "estimatedSetupMinutes": 20,
                  "estimatedRunMinutes": 40
                }
              ],
              "plannedWastePercentage": 3.00,
              "outsourcedPricing": null,
              "outsourcedItemUsages": [
                {
                  "plateId": "plate-of-order-001",
                  "catalogItemId": "__plate__",
                  "catalogItemNameSnapshot": "Plancha cara",
                  "supplierId": "supplier-seed-001",
                  "supplierName": "Preprensa Ext.",
                  "vendorCost": 50000.00,
                  "markupPercent": 40.00,
                  "sellPrice": 70000.00
                }
              ],
              "plates": [
                {
                  "colors": "4 COLORES",
                  "plateTypeId": "plate-type-seed-001",
                  "quantity": 1000,
                  "cavities": 4,
                  "sheetWidthCm": 33.3,
                  "sheetHeightCm": 48.3,
                  "platesCount": 4,
                  "plateReplacement": false
                }
              ]
            }
            """;

    static final String PAPER_CUTTING_BODY = """
            {
              "version": 2,
              "clientSuppliesPaperDefault": false,
              "roundingMargin": 2,
              "plannedMakereadyQuantity": 400.00,
              "completed": true,
              "discountType": "%",
              "discountValue": 0,
              "operatorUserId": null,
              "machineUsages": [
                {
                  "machineId": "machine-seed-corte-001",
                  "estimatedSetupMinutes": 10,
                  "estimatedRunMinutes": 30
                }
              ],
              "outsourcedPricing": null,
              "outsourcedItemUsages": [
                {
                  "plateId": "plate-of-order-001",
                  "catalogItemId": "__plate__",
                  "catalogItemNameSnapshot": "Corte plancha cara",
                  "supplierId": "supplier-seed-001",
                  "supplierName": "Cortes Ext.",
                  "vendorCost": 30000.00,
                  "markupPercent": 50.00,
                  "sellPrice": 45000.00
                }
              ],
              "paperRows": [
                {
                  "plateId": "plate-of-order-001",
                  "cutRowKey": "cut-1",
                  "isMissingSupply": false,
                  "clientSuppliesPaper": false,
                  "paperId": "paper-seed-001",
                  "supplierId": "supplier-seed-001",
                  "cutLayoutId": "cut-layout-seed-001",
                  "paperCutLayoutId": "paper-cut-layout-001",
                  "priceRule": "PREFERRED",
                  "plannedWastePercentage": 2.00,
                  "paperRemnantId": "paper-remnant-seed-001"
                }
              ]
            }
            """;

    static final String PRINTING_BODY = """
            {
              "version": 3,
              "completed": true,
              "operatorUserId": null,
              "plannedOperationalWastePercentage": 3.00,
              "plannedMakereadyQuantity": 400.00,
              "machineUsages": [
                {
                  "machineId": "814ad646-c4fe-42fa-9f13-4a44823e6bee",
                  "estimatedSetupMinutes": 15,
                  "estimatedRunMinutes": 120
                }
              ],
              "outsourcedPricing": null,
              "outsourcedItemUsages": [
                {
                  "plateId": "plate-of-order-001",
                  "catalogItemId": "__plate__",
                  "catalogItemNameSnapshot": "Impresión plancha cara",
                  "supplierId": "supplier-seed-001",
                  "supplierName": "Impresión Ext.",
                  "vendorCost": 120000.00,
                  "markupPercent": 25.00,
                  "sellPrice": 150000.00
                }
              ],
              "prints": [
                {
                  "plateId": "plate-of-order-001",
                  "clientSuppliesSherpa": true,
                  "completed": true,
                  "inkEstimation": {
                    "entries": [
                      {
                        "entradaId": "entry-1",
                        "objectKey": "tmp/company/company-seed-001/ink-estimates/user-1/entry-1/original.pdf",
                        "previewObjectKey": "tmp/company/company-seed-001/ink-estimates/user-1/entry-1/preview.jpg",
                        "contentType": "application/pdf",
                        "sizeBytes": 1048576,
                        "fileName": "arte.pdf",
                        "totalGramsOrder": 624.75
                      }
                    ]
                  },
                  "entries": [
                    {
                      "shotsInkCount": 4,
                      "shotsInks": ["C", "M", "Y", "K"],
                      "reverseInkCount": 0,
                      "reverseInks": [],
                      "basicFlipType": "no-flip",
                      "basicThousandRateId": "thousand-rate-seed-001",
                      "pantoneFlipType": "no-flip",
                      "printingThousandRateId": "printing-thousand-rate-seed-001",
                      "pantonePrintingThousandRateId": null
                    }
                  ]
                }
              ]
            }
            """;

    static final String POSTPRESS_BODY = """
            {
              "version": 4,
              "completed": true,
              "discountType": "$",
              "discountValue": 0,
              "operatorUserId": null,
              "machineUsages": [
                {
                  "machineId": "machine-seed-terminados-001",
                  "estimatedSetupMinutes": 5,
                  "estimatedRunMinutes": 25,
                  "plateId": "plate-of-order-001",
                  "catalogItemId": "finish-seed-001",
                  "catalogItemNameSnapshot": "Barniz UV",
                  "plannedWastePercentage": 3.00
                }
              ],
              "plannedWastePercentage": 3.00,
              "outsourcedPricing": {
                "stage": "FINISHED_PRODUCTS",
                "enabled": true,
                "vendorCost": 200000.00,
                "markupPercent": 50.00,
                "sellPrice": 300000.00,
                "supplierId": "supplier-seed-001",
                "supplierName": "Acabados XYZ",
                "quotedAt": "2026-10-01",
                "quantity": 1000,
                "costResponsibleUserId": "operator-seed-001",
                "costResponsibleUserName": "Operario Preprensa Litografía",
                "quoteValidUntil": "2026-10-15",
                "sentAt": null,
                "sentDescription": null,
                "expectedReturnAt": null,
                "receivedAt": null,
                "receivedByUserId": null,
                "fulfillmentStatus": "PENDING"
              },
              "outsourcedItemUsages": [
                {
                  "plateId": "plate-of-order-001",
                  "catalogItemId": "finish-seed-001",
                  "catalogItemNameSnapshot": "Frente · Barniz UV",
                  "supplierId": "supplier-seed-001",
                  "supplierName": "Acabados XYZ",
                  "vendorCost": 80000.00,
                  "markupPercent": 50.00,
                  "sellPrice": 120000.00
                }
              ],
              "records": [
                {
                  "plateId": "plate-of-order-001",
                  "completed": true,
                  "lines": [
                    {
                      "catalogItemId": "finish-seed-001",
                      "source": "catalog",
                      "areaFactor": 1.0,
                      "goodSizes": 250,
                      "pricingMode": "CM2",
                      "thousandRateId": null
                    }
                  ]
                }
              ]
            }
            """;

    static final String PREPRESS_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-09-24T12:00:00Z",
              "data": {
                "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "companyId": "company-seed-001",
                "version": 2,
                "workName": "Brochure corporativo",
                "status": "PENDING",
                "priorityRank": 1,
                "state": true,
                "machineUsages": [
                  {
                    "phase": "preprensa",
                    "machineId": "machine-seed-preprensa-001",
                    "machineNameSnapshot": "CTP Kodak Trendsetter",
                    "costPerHourSnapshot": 32500.00,
                    "estimatedSetupMinutes": 20,
                    "estimatedRunMinutes": 40,
                    "estimatedMachineCost": 32500.00,
                    "actualSetupMinutes": null,
                    "actualRunMinutes": null,
                    "actualMachineCost": null
                  }
                ],
                "outsourcedItemUsages": [
                  {
                    "productionOrderOutsourcedItemUsageId": "outsourced-item-prepress-001",
                    "phase": "preprensa",
                    "plateId": "plate-of-order-001",
                    "catalogItemId": "__plate__",
                    "catalogItemNameSnapshot": "Plancha cara",
                    "supplierId": "supplier-seed-001",
                    "supplierName": "Preprensa Ext.",
                    "vendorCost": 50000.00,
                    "markupPercent": 40.00,
                    "sellPrice": 70000.00
                  }
                ],
                "outsourcedStages": [],
                "wasteRecords": [
                  {
                    "phase": "preprensa",
                    "wasteCategory": "merma_operativa",
                    "wasteOrigin": "exceso",
                    "materialType": "plancha",
                    "plannedQuantity": 0.12,
                    "actualQuantity": null,
                    "unitCostSnapshot": 15000.00,
                    "plannedCost": 1800.00,
                    "actualCost": null,
                    "note": null
                  }
                ],
                "estimatedMachineCost": 32500.00,
                "estimatedWasteCost": 1800.00
              }
            }
            """;

    static final String POSTPRESS_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-09-24T12:00:00Z",
              "data": {
                "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "companyId": "company-seed-001",
                "version": 5,
                "workName": "Brochure corporativo",
                "status": "PENDING",
                "priorityRank": 1,
                "state": true,
                "machineUsages": [
                  {
                    "phase": "terminados",
                    "machineId": "machine-seed-terminados-001",
                    "machineNameSnapshot": "Plegadora Stahlfolder",
                    "costPerHourSnapshot": 22125.00,
                    "estimatedSetupMinutes": 5,
                    "estimatedRunMinutes": 25,
                    "estimatedMachineCost": 11062.50,
                    "actualSetupMinutes": null,
                    "actualRunMinutes": null,
                    "actualMachineCost": null,
                    "plateId": "plate-of-order-001",
                    "catalogItemId": "finish-seed-001",
                    "catalogItemNameSnapshot": "Barniz UV",
                    "plannedWastePercentage": 3.00
                  }
                ],
                "outsourcedItemUsages": [
                  {
                    "productionOrderOutsourcedItemUsageId": "outsourced-item-001",
                    "phase": "terminados",
                    "plateId": "plate-of-order-001",
                    "catalogItemId": "finish-seed-001",
                    "catalogItemNameSnapshot": "Frente · Barniz UV",
                    "supplierId": "supplier-seed-001",
                    "supplierName": "Acabados XYZ",
                    "vendorCost": 80000.00,
                    "markupPercent": 50.00,
                    "sellPrice": 120000.00
                  }
                ],
                "outsourcedStages": [
                  {
                    "stage": "FINISHED_PRODUCTS",
                    "enabled": true,
                    "vendorCost": 200000.00,
                    "markupPercent": 50.00,
                    "sellPrice": 300000.00,
                    "supplierId": "supplier-seed-001",
                    "supplierName": "Acabados XYZ",
                    "quotedAt": "2026-10-01",
                    "quantity": 1000,
                    "costResponsibleUserId": "operator-seed-001",
                    "costResponsibleUserName": "Operario Preprensa Litografía",
                    "quoteValidUntil": "2026-10-15",
                    "sentAt": "2026-10-20",
                    "sentDescription": "1200 pliegos impresos para barniz UV",
                    "expectedReturnAt": "2026-10-25",
                    "receivedAt": null,
                    "receivedByUserId": null,
                    "fulfillmentStatus": "DISPATCHED"
                  }
                ],
                "wasteRecords": [
                  {
                    "phase": "terminados",
                    "wasteCategory": "merma_operativa",
                    "wasteOrigin": "exceso",
                    "materialType": "acabado",
                    "plannedQuantity": 7.50,
                    "actualQuantity": null,
                    "unitCostSnapshot": 400.00,
                    "plannedCost": 3000.00,
                    "actualCost": null,
                    "note": null
                  }
                ],
                "estimatedMachineCost": 11062.50,
                "estimatedWasteCost": 3000.00
              }
            }
            """;

    static final String FINISHING_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-09-24T12:00:00Z",
              "data": {
                "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "companyId": "company-seed-001",
                "version": 6,
                "workName": "Brochure corporativo",
                "status": "PENDING",
                "priorityRank": 1,
                "state": true,
                "machineUsages": [
                  {
                    "phase": "acabados",
                    "machineId": "machine-seed-acabados-001",
                    "machineNameSnapshot": "Laminadora Autobond",
                    "costPerHourSnapshot": 20750.00,
                    "estimatedSetupMinutes": 5,
                    "estimatedRunMinutes": 25,
                    "estimatedMachineCost": 10375.00,
                    "actualSetupMinutes": null,
                    "actualRunMinutes": null,
                    "actualMachineCost": null,
                    "plateId": "plate-of-order-001",
                    "catalogItemId": "finishing-seed-001",
                    "catalogItemNameSnapshot": "Plastificado mate",
                    "plannedWastePercentage": 2.50
                  }
                ],
                "outsourcedItemUsages": [],
                "outsourcedStages": [],
                "wasteRecords": [
                  {
                    "phase": "acabados",
                    "wasteCategory": "merma_operativa",
                    "wasteOrigin": "exceso",
                    "materialType": "acabado",
                    "plannedQuantity": 7.50,
                    "actualQuantity": null,
                    "unitCostSnapshot": 400.00,
                    "plannedCost": 3000.00,
                    "actualCost": null,
                    "note": null
                  }
                ],
                "estimatedMachineCost": 10375.00,
                "estimatedWasteCost": 3000.00
              }
            }
            """;

    static final String BILLING_BODY = """
            {
              "version": 5,
              "billingDiscountType": "%",
              "billingDiscountValue": 0,
              "clientCostingMode": "exact",
              "clientDiscountType": "%",
              "clientDiscountValue": 0,
              "clientProfitabilityType": "%",
              "clientProfitabilityValue": 20,
              "advancePercentage": 50,
              "clientSignatureName": "Juan Pérez",
              "bankAccountId": "account-seed-001",
              "deliveryStartDate": "2026-08-20",
              "deliveryEndDate": "2026-08-25",
              "completed": true,
              "operatorUserId": null,
              "outsourcedStages": [
                {
                  "stage": "FINISHED_PRODUCTS",
                  "enabled": true,
                  "vendorCost": 200000.00,
                  "markupPercent": 50.00,
                  "sellPrice": 300000.00,
                  "supplierId": "supplier-seed-001",
                  "supplierName": "Acabados XYZ",
                  "quotedAt": "2026-10-01",
                  "quantity": 1000,
                  "costResponsibleUserId": "operator-seed-001",
                  "costResponsibleUserName": "Operario Preprensa Litografía",
                  "quoteValidUntil": "2026-10-15",
                  "sentAt": "2026-10-20",
                  "sentDescription": "1200 pliegos impresos para barniz UV",
                  "expectedReturnAt": "2026-10-25",
                  "receivedAt": "2026-10-24",
                  "receivedByUserId": "operator-seed-003",
                  "fulfillmentStatus": "COMPLETED"
                }
              ]
            }
            """;

    static final String COST_SUMMARY = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-09-24T12:00:00Z",
              "data": {
                "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "companyId": "company-seed-001",
                "estimatedMaterialCost": 1200000.00,
                "estimatedMachineCost": 350000.00,
                "estimatedWasteCost": 48000.00,
                "estimatedMermaCost": 48000.00,
                "estimatedTotalCost": 1598000.00,
                "actualMaterialCost": 1285000.00,
                "actualMachineCost": 410000.00,
                "actualWasteCost": 96000.00,
                "actualMermaCost": 52000.00,
                "actualDesperdicioCost": 44000.00,
                "actualTotalCost": 1791000.00,
                "quotedPrice": 1650000.00,
                "estimatedMargin": 52000.00,
                "actualMargin": -141000.00,
                "actualMarginPct": -8.55,
                "estimatesFrozen": true,
                "estimatesFrozenAt": "2026-09-20T09:15:00",
                "updatedAt": "2026-09-24T12:00:00",
                "desperdicios": [
                  {
                    "phase": "impresion",
                    "wasteOrigin": "exceso",
                    "actualQuantity": 12.00,
                    "actualCost": 44000.00,
                    "note": "Defecto de impresión"
                  }
                ],
                "baselineLines": [
                  {
                    "baselineLineId": "baseline-line-001",
                    "phase": "corte-papel",
                    "lineKind": "PAPER",
                    "sourceRefId": "paper-row-001",
                    "supplyName": "Bond 70x100 75g",
                    "quantity": 500.0000,
                    "unitCost": 1800.0000,
                    "totalCost": 900000.00
                  },
                  {
                    "baselineLineId": "baseline-line-002",
                    "phase": "preprensa",
                    "lineKind": "ASSEMBLY",
                    "sourceRefId": "assembly-price-seed-001",
                    "supplyName": "Montaje brochure",
                    "quantity": 1.0000,
                    "unitCost": 80000.0000,
                    "totalCost": 80000.00
                  },
                  {
                    "baselineLineId": "baseline-line-003",
                    "phase": "impresion",
                    "lineKind": "INK",
                    "sourceRefId": "plate-001",
                    "supplyName": "Tintas plancha cara",
                    "quantity": 1.0000,
                    "unitCost": 45000.0000,
                    "totalCost": 45000.00
                  }
                ],
                "actualCostLines": [
                  {
                    "actualCostLineId": "actual-cost-line-001",
                    "phase": "corte-papel",
                    "baselineLineId": "baseline-line-001",
                    "supplyName": "Bond 70x100 75g",
                    "quantity": 520.0000,
                    "unitCost": 1900.0000,
                    "totalCost": 988000.00,
                    "supplierId": "supplier-seed-001",
                    "supplierName": "Papeles del Norte",
                    "costDate": "2026-09-22",
                    "notes": "Compra urgente + merma de proveedor"
                  }
                ],
                "stageVariances": [
                  {
                    "phase": "corte-papel",
                    "estimatedTotal": 900000.00,
                    "actualTotal": 988000.00,
                    "priceVariance": 52000.00,
                    "quantityVariance": 36000.00,
                    "totalVariance": 88000.00,
                    "stageGain": -88000.00
                  }
                ],
                "varianceTotals": {
                  "estimatedTotal": 900000.00,
                  "actualTotal": 988000.00,
                  "priceVariance": 52000.00,
                  "quantityVariance": 36000.00,
                  "totalVariance": 88000.00,
                  "stageGain": -88000.00
                }
              }
            }
            """;

    static final String COST_BASELINE_LINES = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-09-24T12:00:00Z",
              "data": [
                {
                  "baselineLineId": "baseline-line-001",
                  "phase": "corte-papel",
                  "lineKind": "PAPER",
                  "sourceRefId": "paper-row-001",
                  "supplyName": "Bond 70x100 75g",
                  "quantity": 500.0000,
                  "unitCost": 1800.0000,
                  "totalCost": 900000.00
                },
                {
                  "baselineLineId": "baseline-line-002",
                  "phase": "preprensa",
                  "lineKind": "ASSEMBLY",
                  "sourceRefId": "assembly-price-seed-001",
                  "supplyName": "Montaje brochure",
                  "quantity": 1.0000,
                  "unitCost": 80000.0000,
                  "totalCost": 80000.00
                },
                {
                  "baselineLineId": "baseline-line-003",
                  "phase": "impresion",
                  "lineKind": "INK",
                  "sourceRefId": "plate-001",
                  "supplyName": "Tintas plancha cara",
                  "quantity": 1.0000,
                  "unitCost": 45000.0000,
                  "totalCost": 45000.00
                },
                {
                  "baselineLineId": "baseline-line-004",
                  "phase": "preprensa",
                  "lineKind": "DESIGN",
                  "sourceRefId": null,
                  "supplyName": "Diseño brochure",
                  "quantity": 1.0000,
                  "unitCost": 150000.0000,
                  "totalCost": 150000.00
                }
              ]
            }
            """;

    static final String ACTUAL_COST_LINES = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-09-24T12:00:00Z",
              "data": [
                {
                  "actualCostLineId": "actual-cost-line-001",
                  "phase": "corte-papel",
                  "baselineLineId": "baseline-line-001",
                  "supplyName": "Bond 70x100 75g",
                  "quantity": 520.0000,
                  "unitCost": 1900.0000,
                  "totalCost": 988000.00,
                  "supplierId": "supplier-seed-001",
                  "supplierName": "Papeles del Norte",
                  "costDate": "2026-09-22",
                  "notes": "Compra urgente + merma de proveedor"
                }
              ]
            }
            """;

    static final String ACTUAL_COST_LINE_BODY = """
            {
              "phase": "corte-papel",
              "baselineLineId": "baseline-line-001",
              "supplyName": "Bond 70x100 75g",
              "quantity": 520.00,
              "unitCost": 1900.00,
              "supplierId": "supplier-seed-001",
              "supplierName": "Papeles del Norte",
              "costDate": "2026-09-22",
              "notes": "Compra urgente + merma de proveedor"
            }
            """;

    static final String ACTUAL_COST_LINE_CREATED = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 201,
                "code": "CREATED",
                "description": "Costo real registrado"
              },
              "timestamp": "2026-09-24T12:05:00Z",
              "data": {
                "actualCostLineId": "actual-cost-line-001",
                "phase": "corte-papel",
                "baselineLineId": "baseline-line-001",
                "supplyName": "Bond 70x100 75g",
                "quantity": 520.0000,
                "unitCost": 1900.0000,
                "totalCost": 988000.00,
                "supplierId": "supplier-seed-001",
                "supplierName": "Papeles del Norte",
                "costDate": "2026-09-22",
                "notes": "Compra urgente + merma de proveedor"
              }
            }
            """;

    static final String STATUS_BODY = """
            {
              "version": 6,
              "status": "ANULADA",
              "state": true
            }
            """;

    static final String STATUS_BODY_IN_PROGRESS = """
            {
              "version": 6,
              "status": "IN_PROGRESS",
              "state": true
            }
            """;

    static final String STATUS_BODY_COMPAT_CANCELLED = """
            {
              "version": 6,
              "status": "CANCELLED",
              "state": true
            }
            """;

    /** Respuesta de update-status al pasar a progreso: crea customer_orders. */
    static final String SUCCESS_STATUS_IN_PROGRESS = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-09-09T22:00:00Z",
              "data": {
                "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "companyId": "company-seed-001",
                "orderNumber": "OP-42",
                "customerOrderId": "c0a80163-7b2e-4f1a-9c3d-2e5f6a7b8c9d",
                "odpNumber": "ODP-7",
                "abonosNumber": "ABN-7",
                "version": 7,
                "clientId": "client-seed-001",
                "workName": "Brochure corporativo",
                "orderDate": "2026-08-15",
                "requestedQuantity": 1000,
                "totalToCharge": null,
                "negotiatedAdditionsTotal": 0.00,
                "amountToCollect": null,
                "cantidadDisponible": 0,
                "status": "IN_PROGRESS",
                "priorityRank": 1,
                "state": true,
                "estimatesFrozenAt": "2026-09-09T22:00:00",
                "plates": [],
                "paperRows": [],
                "prints": [],
                "postpressRecords": [],
                "operators": [],
                "stageDiscounts": [],
                "outsourcedStages": [],
                "machineUsages": []
              }
            }
            """;

    /** Respuesta de update-status cuando la OP queda anulada (siempre status=ANULADA). */
    static final String SUCCESS_STATUS_ANULADA = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-09-09T22:00:00Z",
              "data": {
                "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "companyId": "company-seed-001",
                "orderNumber": "OP-42",
                "customerOrderId": null,
                "odpNumber": null,
                "version": 7,
                "clientId": "client-seed-001",
                "workName": "Brochure corporativo",
                "orderDate": "2026-08-15",
                "requestedQuantity": 1000,
                "cantidadDisponible": 500,
                "status": "ANULADA",
                "priorityRank": 1,
                "state": true,
                "estimatesFrozenAt": "2026-09-09T21:00:00",
                "plates": [],
                "paperRows": [],
                "prints": [],
                "postpressRecords": [],
                "operators": [],
                "stageDiscounts": [],
                "outsourcedStages": [],
                "machineUsages": []
              }
            }
            """;

    static final String REPRINT_BODY = """
            {
              "phase": "impresion",
              "quantity": 50.00,
              "wasteReason": "defecto_impresion",
              "machineId": "814ad646-c4fe-42fa-9f13-4a44823e6bee"
            }
            """;

    static final String REPRINT_CREATED = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 201,
                "code": "CREATED",
                "description": "Retrabajo registrado"
              },
              "timestamp": "2026-09-25T17:00:00Z",
              "data": {
                "id": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
                "phase": "impresion",
                "wasteCategory": "desperdicio",
                "wasteOrigin": "retrabajo",
                "materialType": "papel",
                "plannedQuantity": 0.00,
                "actualQuantity": 50.00,
                "unitCostSnapshot": 3666.67,
                "plannedCost": 0.00,
                "actualCost": 183333.50,
                "note": "Defecto de impresión"
              }
            }
            """;

    static final String STAGE_PRIORITIES = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-10-16T15:00:00Z",
              "data": [
                {
                  "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                  "stage": "impresion",
                  "priorityRank": 1
                },
                {
                  "productionOrderId": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
                  "stage": "impresion",
                  "priorityRank": 2
                }
              ]
            }
            """;

    static final String REORDER_BODY = """
            {
              "productionOrderIds": [
                "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "b2c3d4e5-f6a7-8901-bcde-f12345678901"
              ]
            }
            """;

    static final String REORDER_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-10-16T15:00:00Z",
              "data": [
                {
                  "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                  "priorityRank": 1
                },
                {
                  "productionOrderId": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
                  "priorityRank": 2
                }
              ]
            }
            """;

    static final String REORDER_STAGE_BODY = """
            {
              "stage": "impresion",
              "productionOrderIds": [
                "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "b2c3d4e5-f6a7-8901-bcde-f12345678901"
              ]
            }
            """;

    static final String REORDER_STAGE_OK = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "Success"
              },
              "timestamp": "2026-10-16T15:00:00Z",
              "data": [
                {
                  "productionOrderId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                  "stage": "impresion",
                  "priorityRank": 1
                },
                {
                  "productionOrderId": "b2c3d4e5-f6a7-8901-bcde-f12345678901",
                  "stage": "impresion",
                  "priorityRank": 2
                }
              ]
            }
            """;

    private ProductionOrderSwaggerExamples() {
    }
}
