# Database

Status: current. Last checked in full against `V1__create_garage.sql`, `V2__add_login_and_audit.sql`, `V3__remove_manager_role.sql` and `V4__add_payments.sql`: 29 December 2026.

The tables as a picture: [DIAGRAMS.md](DIAGRAMS.md#8-the-database).

| Table | Holds | Rules |
| --- | --- | --- |
| `floor` | `id`, `name` | Name is unique |
| `bay` | `id`, `floor_id`, `name` | Name is unique on its floor |
| `spot` | `id`, `bay_id`, `spot_number`, `status`, `version` | Number is unique in its bay. Status is AVAILABLE or OCCUPIED |
| `parking_record` | `id`, `license_plate`, `spot_id`, `checked_in_at`, `checked_out_at`, `active_spot_id`, `active_plate` | See below |
| `app_user` | `id`, `username`, `password_hash`, `role` | Name is unique and in small letters. Role is ATTENDANT or ADMIN |
| `payment_setting` | `id`, `payment_required` | Exactly one row. FALSE at first |
| `payment` | `id`, `parking_record_id`, `active_record_id`, `idempotency_key`, `amount_paise`, `method`, `status`, `created_at`, `settled_at`, `version` | See below |
| `login_setting` | `id`, `login_required` | Exactly one row |
| `audit_event` | `id`, `happened_at`, `username`, `role`, `action`, `subject` | The app only adds and reads. The name is copied, not linked, so an entry outlives its user |

**One car per spot, one spot per car.** `active_spot_id` and `active_plate` are filled while the car is parked and empty after check-out. Both are unique, and a unique column accepts many empty values. So the database refuses a second active record, while history can grow freely. A check rule keeps the two columns in step with `checked_out_at`.

**One charge per stay.** `active_record_id` works the same way: filled while a payment is pending or approved, empty once declined, and unique. So a stay can have many declined payments, but the database refuses a second charge. `idempotency_key` is unique and goes to the gateway with every try. Amounts are whole paise (100 paise are 1 rupee) and above 0. A check rule keeps `status`, `settled_at` and `active_record_id` in step.

**Version.** `spot.version` and `payment.version` go up with each change. A change based on an older version is refused.

**Status is stored, not calculated,** because a spot can be occupied by hand with no car on record.

Indexes: every unique rule, plus `parking_record_id` for payments, `license_plate` and `checked_in_at` for history and `happened_at` for the audit log. Times are in UTC. `license_plate` is personal data (`SECURITY_COMPLIANCE.md`).
