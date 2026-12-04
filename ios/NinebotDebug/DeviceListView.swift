import SwiftUI

struct DeviceListView: View {
    @EnvironmentObject private var bluetooth: BluetoothManager

    var body: some View {
        NavigationView {
            List {
                Section("蓝牙状态") {
                    Text(bluetooth.stateText)
                    HStack {
                        Button("开始扫描") { bluetooth.startScan() }.buttonStyle(.borderedProminent)
                        Button("停止扫描") { bluetooth.stopScan() }.buttonStyle(.bordered)
                    }
                    if let name = bluetooth.connectedName {
                        HStack {
                            Label(name, systemImage: "dot.radiowaves.left.and.right")
                            Spacer()
                            Button("断开") { bluetooth.disconnect() }
                        }
                    }
                }
                Section("附近设备（\(bluetooth.devices.count)）") {
                    if bluetooth.devices.isEmpty { Text("点击“开始扫描”寻找 BLE 设备").foregroundStyle(.secondary) }
                    ForEach(bluetooth.devices) { device in
                        Button { bluetooth.connect(to: device) } label: {
                            HStack {
                                VStack(alignment: .leading) {
                                    Text(device.name).foregroundStyle(.primary)
                                    Text(device.id.uuidString).font(.caption2).foregroundStyle(.secondary)
                                }
                                Spacer()
                                Image(systemName: "chevron.right").foregroundStyle(.tertiary)
                            }
                        }
                    }
                }
                if !bluetooth.discoveredServices.isEmpty {
                    Section("已发现的 GATT 服务") {
                        ForEach(bluetooth.discoveredServices, id: \.self) { Text($0).font(.caption.monospaced()) }
                    }
                }
                Section("诊断记录") {
                    ForEach(Array(bluetooth.log.enumerated()), id: \.offset) { _, line in
                        Text(line).font(.caption).textSelection(.enabled)
                    }
                }
                Section("移植状态") {
                    Text("目前为 iOS BLE 探测阶段。尚未移植 Encryption2 认证、密钥保存、固件选择或 DIS/TFT IAP 写入。此版本不会向设备发送协议指令或修改固件。")
                        .font(.footnote).foregroundStyle(.secondary)
                }
            }
            .navigationTitle("NinebotDebug iOS")
        }
        .navigationViewStyle(.stack)
    }
}
