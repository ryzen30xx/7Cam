# Flow 1: Server Startup & Background Operation

## 1. Description
This flow describes the sequence of events when the user launches the application, requests necessary permissions, and starts the server to run in the background.

## 2. Activity Diagram

```mermaid
flowchart TD
    Start[User Opens App] --> CheckPerms{Check Permissions}
    
    CheckPerms -->|Camera Denied| ReqCamera[Request Camera Permission]
    ReqCamera -->|Granted| CheckPerms
    ReqCamera -->|Denied| ShowError[Show Fatal Error: Camera Required] --> Exit[Exit App]
    
    CheckPerms -->|Camera Granted| CheckBattery{Battery Optimization Ignored?}
    
    CheckBattery -->|No| ReqBattery[Show Dialog: Request Ignore Battery Optimization]
    ReqBattery --> CheckBattery
    
    CheckBattery -->|Yes| InitUI[Initialize Single Screen UI]
    InitUI --> FetchIP[Fetch Local IP Address]
    FetchIP --> UpdateUI[Display IP:Port on Screen]
    UpdateUI --> WaitAction{User Action}
    
    WaitAction -->|Click Start Server| StartService[Start Foreground Service]
    StartService --> StartCamera[Initialize Camera & 15 FPS Limit]
    StartCamera --> StartSensor[Initialize Tilt Sensor]
    StartSensor --> StartHTTP[Start Embedded HTTP Server]
    StartHTTP --> ServerRunning[Server Running - Broadcasting MJPEG]
    
    ServerRunning --> AppBackground{App put to Background/Screen Off?}
    AppBackground -->|Yes| DozeBypass[Foreground Service & Battery Ignore maintains operation] --> ServerRunning
    
    ServerRunning --> UserStop{User Clicks Stop}
    UserStop --> StopServices[Stop HTTP Server, Camera, Sensor]
    StopServices --> UpdateUIDisconnect[Update UI to Stopped State]
```

## 3. Decision Points & Error Handling
- **Missing Camera Permission**: The app cannot function without the camera. If denied, show an explanatory dialog and close the app.
- **Battery Optimization Denied**: If the user refuses to disable battery optimization, show a warning that the stream may drop when the screen turns off, but allow them to proceed anyway.
- **No Wi-Fi / IP Address**: If the device is not connected to a network, display an error message on the UI prompting the user to connect to Wi-Fi.
- **Port Conflict**: If the default port (e.g., 8080) is in use, attempt to increment the port number (e.g., 8081) and update the UI accordingly.
