# Patients feature module

Keep patient-facing UI, data access, types, and validation in this feature boundary:

```text
patients/
+-- components/       # PatientTable, PatientCard, PatientForm, PatientDetails, PatientFilters, PatientMedicalHistory
+-- hooks/            # usePatients, usePatientDetails, usePatientMutations
+-- services/         # patient.service.ts; calls the shared UserService client
+-- types/            # patient.types.ts
+-- validators/       # patient.schema.ts
```

Components should use feature hooks; hooks should use the feature service; the feature service should reuse shared API clients and types where appropriate. Keep shared UI primitives in `src/shared/components`.
