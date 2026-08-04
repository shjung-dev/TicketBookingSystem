# TicketBookingSystem


                    Client
                       │
                       ▼
                Spring Boot API
                       │
        ┌──────────────┴──────────────┐
        │                             │
        ▼                             ▼
 JWT Authentication              Redis Stock Check
                                      │
                                      ▼
                         Database Transaction
                                      │
                                      ▼
                              Outbox Event
                                      │
                                      ▼
                           Outbox Processor
                                      │
                                      ▼
                                   Kafka
                                      │
                                      ▼
                               Order Consumer
                                      │
                                      ▼
                         Update Order & Inventory
