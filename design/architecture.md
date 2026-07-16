# System Architecture - 7Cam Local Camera Server

## 1. Overview
7Cam is an Android application designed to turn old Android smartphones (Android 6.0+) into a local camera server. The system captures video from the device's rear camera, encodes it efficiently, and broadcasts it over a local network (Wi-Fi/LAN) using a lightweight HTTP server.

## 2. Architecture Diagram

```mermaid
graph TD
    A[Camera API (CameraX/Camera1)] -->|Raw Frames| B[Frame Processing & Encoding]
    B -->|JPEG Frames - Max 15 FPS| C[Internal HTTP Server]
    D[Tilt Sensor / Accelerometer] -->|Orientation Data| B
    C -->|HTTP/MJPEG Stream| E[Local Network Clients]
    E -->|Browser / VLC| C
    
    subgraph Android OS
        A
        B
        C
        D
        F[Battery Optimization Manager] -.->|Bypass Doze Mode| C
    end
```

## 3. Core Components

### 3.1 Camera Source (Camera API)
- **Implementation**: Use CameraX for Android 21+ or fallback to Camera1 API for Android 6.0 compatibility if needed.
- **Responsibility**: Capture raw video frames from the rear camera.
- **Constraints**: Force framerate limit to 15 FPS to prevent overheating on older devices.

### 3.2 Frame Processing & Orientation
- **Implementation**: SensorEventListener (Accelerometer) and matrix transformation.
- **Responsibility**: 
  - Compress raw frames into JPEG format.
  - Listen to the tilt sensor to detect whether the phone is in Portrait or Landscape mode.
  - Rotate the frames dynamically based on the detected orientation before serving them.

### 3.3 Internal Broadcast Server
- **Implementation**: A lightweight embedded HTTP server (e.g., NanoHTTPD).
- **Protocol**: HTTP MJPEG (Motion JPEG). 
  - *Reasoning*: MJPEG is extremely simple to implement, requires very little processing overhead compared to H.264/RTSP encoding, and is universally supported natively by all modern web browsers without requiring plugins.
- **Responsibility**: 
  - Bind to a specific port (e.g., 8080) on the device's local IP address.
  - Serve a minimal HTML page to clients containing the camera stream and a basic UI.
  - Broadcast the MJPEG stream continuously to connected clients.
- **Authentication**: None. Designed strictly for secure, isolated local networks.

### 3.4 Power Management
- **Implementation**: `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` Intent and Foreground Service with a persistent notification.
- **Responsibility**: Ensure the HTTP server and Camera capture pipeline remain active even when the screen is turned off or the app goes into the background, bypassing Android's Doze mode.
