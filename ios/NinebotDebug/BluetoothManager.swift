import CoreBluetooth
import Foundation

struct NearbyDevice: Identifiable {
    let peripheral: CBPeripheral
    var name: String { peripheral.name ?? "未命名设备" }
    var id: UUID { peripheral.identifier }
}

@MainActor
final class BluetoothManager: NSObject, ObservableObject {
    @Published private(set) var stateText = "正在初始化蓝牙…"
    @Published private(set) var devices: [NearbyDevice] = []
    @Published private(set) var connectedName: String?
    @Published private(set) var discoveredServices: [String] = []
    @Published private(set) var log: [String] = []

    private var central: CBCentralManager!
    private var knownIDs = Set<UUID>()
    private var selectedPeripheral: CBPeripheral?

    private let supportedServices: [CBUUID] = [
        CBUUID(string: "6E400001-B5A3-F393-E0A9-E50E24DCCA9E"),
        CBUUID(string: "6E400001-0000-0000-006E-696E65626F74")
    ]

    override init() {
        super.init()
        central = CBCentralManager(delegate: self, queue: .main)
    }

    func startScan() {
        guard central.state == .poweredOn else { stateText = "请开启蓝牙并允许此 App 使用蓝牙"; return }
        devices.removeAll()
        knownIDs.removeAll()
        discoveredServices.removeAll()
        log.insert("开始扫描附近 BLE 设备", at: 0)
        stateText = "正在扫描…"
        central.scanForPeripherals(withServices: nil, options: [CBCentralManagerScanOptionAllowDuplicatesKey: false])
    }

    func stopScan() {
        central.stopScan()
        if central.state == .poweredOn { stateText = "扫描已停止" }
    }

    func connect(to device: NearbyDevice) {
        stopScan()
        discoveredServices.removeAll()
        selectedPeripheral = device.peripheral
        device.peripheral.delegate = self
        stateText = "正在连接：\(device.name)"
        central.connect(device.peripheral, options: nil)
    }

    func disconnect() {
        guard let peripheral = selectedPeripheral else { return }
        central.cancelPeripheralConnection(peripheral)
    }

    private func appendLog(_ message: String) {
        log.insert(message, at: 0)
        if log.count > 40 { log.removeLast(log.count - 40) }
    }
}

extension BluetoothManager: CBCentralManagerDelegate {
    nonisolated func centralManagerDidUpdateState(_ central: CBCentralManager) {
        Task { @MainActor in
            switch central.state {
            case .poweredOn: stateText = "蓝牙已就绪"
            case .poweredOff: stateText = "蓝牙已关闭"
            case .unauthorized: stateText = "没有蓝牙权限"
            case .unsupported: stateText = "此设备不支持 BLE"
            case .resetting: stateText = "蓝牙正在重置…"
            case .unknown: stateText = "蓝牙状态未知"
            @unknown default: stateText = "未知蓝牙状态"
            }
        }
    }

    nonisolated func centralManager(_ central: CBCentralManager, didDiscover peripheral: CBPeripheral, advertisementData: [String: Any], rssi RSSI: NSNumber) {
        Task { @MainActor in
            guard !knownIDs.contains(peripheral.identifier) else { return }
            knownIDs.insert(peripheral.identifier)
            devices.append(NearbyDevice(peripheral: peripheral))
            devices.sort { $0.name.localizedCaseInsensitiveCompare($1.name) == .orderedAscending }
        }
    }

    nonisolated func centralManager(_ central: CBCentralManager, didConnect peripheral: CBPeripheral) {
        Task { @MainActor in
            selectedPeripheral = peripheral
            connectedName = peripheral.name ?? "未命名设备"
            stateText = "已连接，正在读取 GATT 服务…"
            appendLog("已连接到 \(connectedName ?? "设备")")
            peripheral.discoverServices(nil)
        }
    }

    nonisolated func centralManager(_ central: CBCentralManager, didFailToConnect peripheral: CBPeripheral, error: Error?) {
        Task { @MainActor in
            connectedName = nil
            stateText = "连接失败：\(error?.localizedDescription ?? "未知错误")"
            appendLog(stateText)
        }
    }

    nonisolated func centralManager(_ central: CBCentralManager, didDisconnectPeripheral peripheral: CBPeripheral, error: Error?) {
        Task { @MainActor in
            connectedName = nil
            discoveredServices.removeAll()
            stateText = error.map { "已断开：\($0.localizedDescription)" } ?? "已断开连接"
            appendLog(stateText)
        }
    }
}

extension BluetoothManager: CBPeripheralDelegate {
    nonisolated func peripheral(_ peripheral: CBPeripheral, didDiscoverServices error: Error?) {
        Task { @MainActor in
            if let error { stateText = "读取服务失败：\(error.localizedDescription)"; appendLog(stateText); return }
            let services = peripheral.services ?? []
            discoveredServices = services.map { $0.uuid.uuidString }.sorted()
            let matched = services.contains { supportedServices.contains($0.uuid) }
            stateText = matched ? "已连接 Ninebot GATT 服务（仅检测，尚未认证）" : "已连接，但未找到预期的 Ninebot GATT 服务"
            appendLog(stateText)
            for service in services { peripheral.discoverCharacteristics(nil, for: service) }
        }
    }

    nonisolated func peripheral(_ peripheral: CBPeripheral, didDiscoverCharacteristicsFor service: CBService, error: Error?) {
        Task { @MainActor in
            if let error { appendLog("特征读取失败：\(error.localizedDescription)"); return }
            let names = (service.characteristics ?? []).map { $0.uuid.uuidString }
            appendLog("服务 \(service.uuid.uuidString)：\(names.joined(separator: ", "))")
        }
    }
}
