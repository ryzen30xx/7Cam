# Screen Descriptions - 7Cam Local Camera Server

## 1. Design Philosophy
The application strictly follows a "Single-Screen Interface" model. The goal is to minimize user interactions required to get the server running. The UI must be highly visible and clear, with high contrast, ensuring the IP address is readable from a distance.

## 2. Main Screen (Dashboard)

### 2.1 Layout Structure
The screen is vertically divided into two primary sections (50/50 or 60/40 split):

**Top Half: Camera Preview Area**
- **Camera Viewport**: Displays the real-time feed from the rear camera.
- **Orientation Behavior**: The viewport visually rotates its content to match gravity based on the device's tilt sensor, ensuring the preview reflects exactly what is being broadcasted over the web server.
- **Overlay (Optional)**: A subtle "Live" red dot indicator when the server is actively broadcasting.

**Bottom Half: Control & Information Panel**
- **Background**: Solid dark color (e.g., `#121212`) to save battery on AMOLED screens and provide high contrast.
- **Status Indicator**: Text indicating "Server Status: Stopped" (Red/Gray) or "Server Status: Running" (Green).
- **Access Address**: Extremely large, bold typography displaying the connection URL.
  - Example: `http://192.168.1.15:8080`
  - If Wi-Fi is disconnected, this shows "No Network Connection".
- **Toggle Button**: A large, easily tappable FAB (Floating Action Button) or wide pill-shaped button.
  - State 1: "START SERVER" (Primary color, e.g., Blue or Green).
  - State 2: "STOP SERVER" (Warning color, e.g., Red).

### 2.2 Navigation
- **In**: Launching the app lands directly on this screen.
- **Out**: Pressing the back button exits the app. If the server is running, show a confirmation toast or dialog: "Server is still running in background."

## 3. System Dialogs

### 3.1 Permission Request (Camera)
- Standard Android OS dialog requesting `CAMERA` permission.

### 3.2 Battery Optimization Request
- Standard Android OS dialog launched via `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`.
- *Pre-dialog context*: If the user denies it the first time, show an in-app explanatory dialog before requesting again: "To keep the camera server running when your screen turns off, 7Cam needs to be excluded from battery optimization."
