import hashlib,json,re,xml.etree.ElementTree as ET
from pathlib import Path
root=Path(__file__).resolve().parents[1]
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
ns='{http://schemas.android.com/apk/res/android}'
perms={e.get(ns+'name') for e in manifest.findall('uses-permission')}
assert perms=={'android.permission.INTERNET','android.permission.POST_NOTIFICATIONS','android.permission.SCHEDULE_EXACT_ALARM','android.permission.RECEIVE_BOOT_COMPLETED','android.permission.VIBRATE'}
app=manifest.find('application')
assert app.get(ns+'allowBackup')=='false'
assert all(r.get(ns+'exported')=='false' for r in app.findall('receiver'))
assert {r.get(ns+'name') for r in app.findall('receiver')}=={'.PrayerReceiver','.RescheduleReceiver'}
actions={a.get(ns+'name') for a in app.findall('receiver/intent-filter/action')}
assert {'android.intent.action.BOOT_COMPLETED','android.intent.action.MY_PACKAGE_REPLACED','android.intent.action.TIME_SET','android.intent.action.TIMEZONE_CHANGED','android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED'}<=actions
src='\n'.join(p.read_text() for p in (root/'app/src/main/java').rglob('*.java'))
assert 'NotificationListenerService' not in src and 'AccessibilityService' not in src and 'setExactAndAllowWhileIdle' in src and 'FLAG_IMMUTABLE' in src
assert 'android.resource://' in src and 'SCHEDULE_EXACT_ALARM' in src and 'POST_NOTIFICATIONS' in src
for f in (root/'app/src/main/res').rglob('*.xml'):ET.parse(f)
assert (root/'.github/workflows/build-apk.yml').exists()
assert (root/'app/src/main/res/raw/adhan.mp3').stat().st_size>0
print(json.dumps({'pass':True,'checks':'manifest permission allowlist, nonexported receivers, reboot/time-change actions, source patterns, resources and build script','permissions':sorted(perms),'audio_sha256':hashlib.sha256((root/'app/src/main/res/raw/adhan.mp3').read_bytes()).hexdigest(),'scope':'static checks; no Android SDK or device test'},indent=2))
