import SwiftUI

@main
struct NinebotDebugApp: App {
    @StateObject private var bluetooth = BluetoothManager()

    var body: some Scene {
        WindowGroup {
            DeviceListView()
                .environmentObject(bluetooth)
        }
    }
}
