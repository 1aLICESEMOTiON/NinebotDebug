# Recommended firmware assets

The repository includes the recommended firmware files used by the built-in
recommended-firmware buttons.

The application expects the following filenames. Add firmware only after
confirming that the model, board target and hash are correct.

```text
DIS_WMDLB25FKA0960_v601_blueEncrypt.bin
DIS_WMDLB25FKA0960_v601_time_voltage_v1_blueEncrypt.bin
DIS_WMDLB25FKA0960_v601_display_full_v4_time_voltage_v1_blueEncrypt.bin
TFT_Z019CYX25E8C8297_v341_blueEncrypt.bin
TFT_Z019CYX25E8C8297_v341_custom_eye_blueEncrypt.bin
```

The SHA-256 constants used by the application are defined in
`VehicleHandshakeActivity.java`.

Custom firmware does not need to be copied into this directory. The application
also supports Android's system document picker. Recommended-firmware buttons
still read the exact filenames above from this directory.

The removed boot-animation packages are intentionally not included.
