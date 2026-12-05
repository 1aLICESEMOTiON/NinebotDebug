import CommonCrypto
import Foundation

/// iOS port of the Android Ninebot Encryption2 frame implementation.
final class NinebotEncryption2 {
    struct DecryptedFrame {
        let counter: UInt16
        let macIsValid: Bool
        let plaintext: Data
    }

    private static let apkConstant = Self.hex("97CFB802844143DE56002B3B34780A5D")
    private var initialMask: [UInt8]
    private var sessionKey: [UInt8]?
    private var authParameter: [UInt8]?
    private let fallbackPassword: [UInt8]

    init(bluetoothName: String) throws {
        let encoded = Self.ascii(bluetoothName)
        var first16 = [UInt8](repeating: 0, count: 16)
        for index in 0..<min(16, encoded.count) { first16[index] = encoded[index] }
        fallbackPassword = encoded.count > 16 ? Array(encoded.suffix(16)) : first16
        let digest = try Self.sha1(first16 + Self.apkConstant)
        initialMask = try Self.aesBlock(Array(digest.prefix(16)), Self.apkConstant)
    }

    func establish(password16: Data, auth16: Data) throws {
        guard password16.count == 16, auth16.count == 16 else {
            throw CryptoError.invalidLength("password and auth must be 16 bytes")
        }
        sessionKey = Array(try Self.sha1(Array(password16) + Array(auth16)).prefix(16))
        authParameter = Array(auth16)
    }

    func establishPairing(auth16: Data) throws {
        try establish(password16: Data(fallbackPassword), auth16: auth16)
    }

    func encryptInitial(_ plaintext: Data) throws -> Data {
        let input = Array(plaintext)
        try Self.requirePlainFrame(input)
        var body = [UInt8](repeating: 0, count: input.count - 3)
        var sum = 0
        for index in 3..<input.count {
            sum = (sum + Int(input[index])) & 0xFFFF
            body[index - 3] = input[index] ^ initialMask[(index - 3) & 15]
        }
        let complemented = (~sum) & 0xFFFF
        return Data(Array(input[0..<3]) + body + [0, 0,
            UInt8(complemented & 0xFF), UInt8((complemented >> 8) & 0xFF), 0, 0])
    }

    func decryptInitial(_ frame: Data) throws -> Data {
        var input = Array(frame)
        guard input.count >= 9 else { throw CryptoError.invalidFrame("initial frame too short") }
        input.removeLast(6)
        for index in 3..<input.count { input[index] ^= initialMask[(index - 3) & 15] }
        return Data(input)
    }

    func encryptFrame(counter: UInt16, plaintext: Data) throws -> Data {
        let input = Array(plaintext)
        try Self.requirePlainFrame(input)
        let key = try requireSession()
        let body = try counterXor(counter: counter, body: Array(input.dropFirst(3)), key: key)
        let tag = try mac(counter: counter, plaintext: input, key: key)
        return Data(Array(input.prefix(3)) + body + tag + [UInt8(counter >> 8), UInt8(counter & 0xFF)])
    }

    func decryptFrame(_ frame: Data) throws -> DecryptedFrame {
        let input = Array(frame)
        guard input.count >= 9 else { throw CryptoError.invalidFrame("frame too short") }
        let key = try requireSession()
        let counter = UInt16(input[input.count - 2]) << 8 | UInt16(input[input.count - 1])
        let body = try counterXor(counter: counter,
                                  body: Array(input[3..<(input.count - 6)]),
                                  key: key)
        let plaintext = Array(input[0..<3]) + body
        let expected = try mac(counter: counter, plaintext: plaintext, key: key)
        let actual = Array(input[(input.count - 6)..<(input.count - 2)])
        return DecryptedFrame(counter: counter,
                              macIsValid: expected == actual,
                              plaintext: Data(plaintext))
    }

    private func counterXor(counter: UInt16, body: [UInt8], key: [UInt8]) throws -> [UInt8] {
        let nonce = makeNonce(counter)
        var result = [UInt8](repeating: 0, count: body.count)
        var blockIndex = 1
        var offset = 0
        while offset < body.count {
            var block = [UInt8](repeating: 0, count: 16)
            block[0] = 1
            block[1..<14] = nonce[...] as? ArraySlice<UInt8> as! ArraySlice<UInt8>
            block[15] = UInt8(blockIndex & 0xFF)
            let mask = try Self.aesBlock(key, block)
            let length = min(16, body.count - offset)
            for i in 0..<length { result[offset + i] = body[offset + i] ^ mask[i] }
            offset += length
            blockIndex += 1
        }
        return result
    }

    private func mac(counter: UInt16, plaintext: [UInt8], key: [UInt8]) throws -> [UInt8] {
        let nonce = makeNonce(counter)
        var block = [UInt8](repeating: 0, count: 16)
        block[0] = 0x59
        block[1...13] = nonce[0...12]
        block[15] = UInt8((plaintext.count - 3) & 0xFF)
        var state = try Self.aesBlock(key, block)
        state = try Self.aesBlock(key, Self.xor(state, Self.padded(Array(plaintext.prefix(3)))))

        var offset = 3
        while offset < plaintext.count {
            let length = min(16, plaintext.count - offset)
            var bodyBlock = [UInt8](repeating: 0, count: 16)
            bodyBlock.replaceSubrange(0..<length, with: plaintext[offset..<(offset + length)])
            state = try Self.aesBlock(key, Self.xor(state, bodyBlock))
            offset += length
        }

        block[0] = 1
        block[15] = 0
        let mask = try Self.aesBlock(key, block)
        return (0..<4).map { state[$0] ^ mask[$0] }
    }

    private func makeNonce(_ counter: UInt16) -> [UInt8] {
        var nonce = [UInt8](repeating: 0, count: 13)
        nonce[2] = UInt8(counter >> 8)
        nonce[3] = UInt8(counter & 0xFF)
        if let authParameter {
            for index in 0..<8 { nonce[4 + index] = authParameter[index] }
        }
        return nonce
    }

    private func requireSession() throws -> [UInt8] {
        guard let key = sessionKey, authParameter != nil else {
            throw CryptoError.sessionNotEstablished
        }
        return key
    }

    private static func requirePlainFrame(_ frame: [UInt8]) throws {
        guard frame.count >= 3, frame[0] == 0x5A, frame[1] == 0xA5 else {
            throw CryptoError.invalidFrame("invalid Ninebot plain frame")
        }
    }

    private static func aesBlock(_ key: [UInt8], _ block: [UInt8]) throws -> [UInt8] {
        guard key.count == kCCKeySizeAES128, block.count == kCCBlockSizeAES128 else {
            throw CryptoError.invalidLength("AES-128 requires 16-byte key and block")
        }
        var output = [UInt8](repeating: 0, count: kCCBlockSizeAES128)
        var moved = 0
        let status = key.withUnsafeBytes { keyBytes in
            block.withUnsafeBytes { inputBytes in
                output.withUnsafeMutableBytes { outputBytes in
                    CCCrypt(CCOperation(kCCEncrypt), CCAlgorithm(kCCAlgorithmAES),
                            CCOptions(kCCOptionECBMode), keyBytes.baseAddress,
                            key.count, nil, inputBytes.baseAddress, block.count,
                            outputBytes.baseAddress, output.count, &moved)
                }
            }
        }
        guard status == kCCSuccess, moved == 16 else { throw CryptoError.cryptoFailure(status) }
        return output
    }

    private static func sha1(_ bytes: [UInt8]) throws -> [UInt8] {
        var digest = [UInt8](repeating: 0, count: Int(CC_SHA1_DIGEST_LENGTH))
        CC_SHA1(bytes, CC_LONG(bytes.count), &digest)
        return digest
    }

    private static func padded(_ bytes: [UInt8]) -> [UInt8] {
        var result = [UInt8](repeating: 0, count: 16)
        result.replaceSubrange(0..<min(bytes.count, 16), with: bytes.prefix(16))
        return result
    }

    private static func xor(_ left: [UInt8], _ right: [UInt8]) -> [UInt8] {
        zip(left, right).map { $0 ^ $1 }
    }

    private static func ascii(_ string: String) -> [UInt8] {
        Array(string.utf8)
    }

    private static func hex(_ value: String) -> [UInt8] {
        stride(from: 0, to: value.count, by: 2).compactMap { offset in
            let start = value.index(value.startIndex, offsetBy: offset)
            let end = value.index(start, offsetBy: 2)
            return UInt8(value[start..<end], radix: 16)
        }
    }

    enum CryptoError: Error, LocalizedError {
        case invalidLength(String)
        case invalidFrame(String)
        case sessionNotEstablished
        case cryptoFailure(CCCryptorStatus)

        var errorDescription: String? {
            switch self {
            case .invalidLength(let message), .invalidFrame(let message): return message
            case .sessionNotEstablished: return "Encryption2 session is not established"
            case .cryptoFailure(let status): return "AES failed: \(status.rawValue)"
            }
        }
    }
}
