@echo off
rem Double-click to open the emulator window with mouse (touch) input enabled.
rem Without "-screen multi-touch" this AVD boots with no touch device, so clicks do nothing.
start "" "%LOCALAPPDATA%\Android\Sdk\emulator\emulator.exe" -avd Pixel_8_API_37 -no-snapshot-load -screen multi-touch -gpu swiftshader_indirect -no-audio -no-boot-anim
