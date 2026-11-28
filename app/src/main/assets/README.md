# Recommended firmware assets

The repository includes the recommended firmware files used by the built-in
recommended-firmware buttons.

The application expects the following filenames. Add firmware only after
confirming that the model, board target and hash are correct.

```text
DIS_WMDLB25FKA0960_v601_blueEncrypt.bin
DIS_WMDLB25FKA0960_v601_speed.bin
DIS_WMDLB25FKA0960_v601_time_voltage_v1_blueEncrypt.bin
DIS_WMDLB25FKA0960_v601_time_voltage_v2_index33_blueEncrypt.bin
DIS_WMDLB25FKA0960_v601_display_full_v4_time_voltage_v1_blueEncrypt.bin
DIS_WMDLB25FKA0960_v601_display_full_v4_time_voltage_v2_index33_blueEncrypt.bin
TFT_Z019CYX25E8C8297_v341_blueEncrypt.bin
TFT_Z019CYX25E8C8297_v341_custom_eye_blueEncrypt.bin
```

Time-voltage variants:

```text
V1: DIS property 0xB1
V2: DIS property 0x33, matching the protector-board voltage
```

```text
9374BE930B5C176270A3C2E0001A9FBFE8B1AC5095C890A1DB170822BEAF23E5
  DIS_WMDLB25FKA0960_v601_time_voltage_v2_index33_blueEncrypt.bin

EEFCB3C7A4A13F295E041A79B0FF09AC0CC434E37A0F8DB7102446C5AE1C74DC
  DIS_WMDLB25FKA0960_v601_display_full_v4_time_voltage_v2_index33_blueEncrypt.bin
```

The SHA-256 constants used by the application are defined in
`VehicleHandshakeActivity.java`.

```text
896707ACFF852BA2C8902AD6C9B424690130E72B3B2F5094EA0F0B3939B99973
  DIS_WMDLB25FKA0960_v601_speed.bin
```

Custom firmware does not need to be copied into this directory. The application
also supports Android's system document picker. Recommended-firmware buttons
still read the exact filenames above from this directory.

The removed boot-animation packages are intentionally not included.
