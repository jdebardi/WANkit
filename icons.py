for name,path in dict(cell='M1 1H8V3H3V5H8V12H1V10H6V7H1Z M10 1H17V3H12V10H15V8H14V6H17V12H10Z M1 23V20H4V23Z M6 23V17H9V23Z M11 23V14H14V23Z M16 23V13H19V23Z ',eth='M1 14L7 8V12H17V8L23 14L17 20V16H7V20Z M9 1H15V6H11V7H15V9H9V4H13V3H9Z',wifi='M1 9Q7 4 14 6L14 9Q8 7 3 12Z M5 14Q11 9 18 14L16 17Q11 14 7 17Z M9 19Q11 17 14 19L11.5 23Z M16 1H23V8H21L24 12H21L18 8V12H16Z M18 3V6H21V3Z').items():
 open('res/drawable/'+name+'.xml','w').write('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillType="evenOdd" android:fillColor="#FFFFFFFF" android:pathData="'+path+'"/></vector>')
open('res/drawable/sample1.xml','w').write('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M1 1H8V3H3V5H8V11H1V9H6V7H1Z M10 1H17V3H12V9H15V7H14V5H17V11H10Z M0 15L3 13H5V23H2V16H0Z"/><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M8.0 23v-3h2.5v3Z"/><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M11.25 23v-5h2.5v5Z"/><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M14.5 23v-7h2.5v7Z"/><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M17.75 23v-9h2.5v9Z"/><path android:fillColor="#FFFFFFFF" android:fillAlpha="0.22" android:fillType="evenOdd" android:pathData="M21.0 23v-11h2.5v11Z"/></vector>')
open('res/drawable/sample2.xml','w').write('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M1 1H3V5H6V1H8V11H6V7H1Z M10 1H17V3H12V9H15V7H14V5H17V11H10Z M0 13H7V19H2V21H7V23H0V17H5V15H0Z"/><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M8.0 23v-3h2.5v3Z"/><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M11.25 23v-5h2.5v5Z"/><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M14.5 23v-7h2.5v7Z"/><path android:fillColor="#FFFFFFFF" android:fillAlpha="0.22" android:fillType="evenOdd" android:pathData="M17.75 23v-9h2.5v9Z"/><path android:fillColor="#FFFFFFFF" android:fillAlpha="0.22" android:fillType="evenOdd" android:pathData="M21.0 23v-11h2.5v11Z"/></vector>')
open('res/drawable/operator1.xml','w').write('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M1 7H9V9H4V11H8V13H4V15H9V17H1Z M12 7H20V9H15V11H19V13H15V15H20V17H12Z"/></vector>')
open('res/drawable/operator2.xml','w').write('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#FFFFFFFF" android:fillAlpha="1" android:fillType="evenOdd" android:pathData="M0 7H3L5 14L7 7H10L7 17H3Z M13 7H22V9H16V11H21V13H16V17H13Z"/></vector>')
for name,path in {
    "connected":"M1 4H23V19H1Z M3 6V17H21V6Z M5 11L7 9L10 12L17 6L19 8L10 16Z M7 21H17V23H7Z",
    "unavailable":"M1 4H23V19H1Z M3 6V17H21V6Z M8 9L10 7L12 9L14 7L16 9L14 11L16 13L14 15L12 13L10 15L8 13L10 11Z M7 21H17V23H7Z",
    "pending":"M1 4H23V19H1Z M3 6V17H21V6Z M5 10H8V13H5Z M10 10H13V13H10Z M15 10H18V13H15Z M7 21H17V23H7Z"
}.items():
    open('res/drawable/'+name+'.xml','w').write('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillType="evenOdd" android:fillColor="#FFFFFFFF" android:pathData="'+path+'"/></vector>')
import os
os.makedirs('out/generated',exist_ok=True)
def vector(name,paths):
    with open('res/drawable/'+name+'.xml','w') as f:
        f.write('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">')
        for path,alpha in paths:
            f.write(f'<path android:fillColor="#FFFFFFFF" android:fillAlpha="{alpha}" android:fillType="evenOdd" android:pathData="{path}"/>')
        f.write('</vector>')
three='M1 1H8V11H1V9H6V7H2V5H6V3H1Z'
four='M1 1H3V5H6V1H8V11H6V7H1Z'
five='M1 1H8V3H3V5H8V11H1V9H6V7H1Z'
g=' M10 1H17V3H12V9H15V7H14V5H17V11H10Z'
plus=' M20 2H22V5H24V7H22V10H20V7H18V5H20Z'
ids=[]
vector('op_o2',[('M2 6H11V18H2Z M4 8V16H9V8Z M13 6H22V13H15V16H22V18H13V11H20V8H13Z',1)])
vector('op_three',[('M6 4H18V20H6V17H15V13H8V10H15V7H6Z',1)])
for sim,num in enumerate(['','M0 15L3 13H5V23H2V16H0Z','M0 13H7V19H2V21H7V23H0V17H5V15H0Z']):
    for tech,top in enumerate(['M5 1H13V3H7V9H13V11H5Z',three+g,four+g,four+g+plus,five+g]):
        for n in range(7):
            icon='radio_'+str(len(ids))
            ids.append('R.drawable.'+icon)
            bars=[(f'M{8+i*3.25} 23v-{3+i*2}h2.5v{3+i*2}Z',1 if i<n else .22) for i in range(5)]
            if n==6:bars=[('M12 13H20V19H17V20H15V17H18V15H12Z M15 21H17V23H15Z',1)]
            if tech==0 and n==6:
                tower='M12 5A3 3 0 1 1 11.99 5Z M11 12H13L17 23H14L12 16L10 23H7Z M6 3Q1 8 6 13L8 11Q5 8 8 5Z M18 3Q23 8 18 13L16 11Q19 8 16 5Z M3 0Q-3 8 3 16L5 14Q0 8 5 2Z M21 0Q27 8 21 16L19 14Q24 8 19 2Z'
                vector(icon,[(tower,1)]+([(num,1)] if num else []))
            else:
                vector(icon,[(top+' '+num,1)]+bars)
open('out/generated/RadioIds.java','w').write('package com.jdebardi.wankit; final class RadioIds { static final int[] ids={'+','.join(ids)+'}; }')
vector('eth1',[('M1 15L7 9V13H17V9L23 15L17 21V17H7V21Z M9 3L12 1H14V10H11V5H9Z',1)])
vector('multi',[('M1 5H15V1L23 7L15 13V9H1Z M23 15H9V11L1 17L9 23V19H23Z',1)])
for level in range(5):
    paths=['M8 20Q11 18 14 20L11 24Z','M5 16Q11 12 17 16L15 19Q11 16 7 19Z','M2 12Q8 8 14 10V13Q9 11 4 15Z','M0 8Q6 4 14 5V8Q7 7 2 11Z']
    vector('wr'+str(level),[('M16 1H23V8H21L24 12H21L18 8V12H16Z M18 3V6H21V3Z',1)]+[(p,1 if i<level else .28) for i,p in enumerate(paths)])
vector('monitor_dot',[('M9 9H15V15H9Z',1)])
# Adaptive launcher, centred inside the circular safe area.
five_g='M33 31H52V36H39V40H46Q53 40 53 47Q53 55 46 55H33V50H46Q48 50 48 47.5Q48 45 46 45H33Z M75 31V36H65Q61 36 61 40V46Q61 50 65 50H70V46H65V41H76V55H64Q55 55 55 46V40Q55 31 64 31Z'
steps=' '.join(f'M{x} 75V{y+1}q0 -1 1 -1h5q1 0 1 1V75q0 1 -1 1h-5q-1 0 -1 -1Z' for x,y in zip([32,41,50,59,68],[71,68,65,62,59]))
mark=f'<path android:fillColor="#F4FCFF" android:pathData="{five_g}"/><path android:fillColor="#67F5CE" android:pathData="{steps}"/>'
def brand_asset(name,content):
    with open('res/drawable/'+name+'.xml','w') as f:
        f.write('<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">'+content+'</vector>')
brand_asset('launcher_fg',mark)
brand_asset('launcher_bg','<path android:fillColor="#101E28" android:pathData="M0 0H108V108H0Z"/>')
brand_asset('brand','<path android:fillColor="#101E28" android:pathData="M0 0H108V108H0Z"/><group android:pivotX="54" android:pivotY="54" android:scaleX="1.8" android:scaleY="1.8">'+mark+'</group>')
with open('res/drawable/launcher.xml','w') as f:
    f.write('<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android"><background android:drawable="@drawable/launcher_bg"/><foreground android:drawable="@drawable/launcher_fg"/></adaptive-icon>')
# Five columns per glyph. Each bit is a row in the Wi-Fi marker.
alphabet=[
 [126,9,9,9,126],[127,73,73,73,54],[62,65,65,65,34],[127,65,65,34,28],
 [127,73,73,73,65],[127,9,9,9,1],[62,65,73,73,122],[127,8,8,8,127],
 [65,65,127,65,65],[32,64,65,63,1],[127,8,20,34,65],[127,64,64,64,64],
 [127,2,12,2,127],[127,4,8,16,127],[62,65,65,65,62],[127,9,9,9,6],
 [62,65,81,33,94],[127,9,25,41,70],[38,73,73,73,50],[1,1,127,1,1],
 [63,64,64,64,63],[31,32,64,32,31],[127,32,24,32,127],[99,20,8,20,99],
 [3,4,120,4,3],[97,81,73,69,67]]
markers=[]
for i,columns in enumerate(alphabet):
    glyph=' '.join(f'M{15+x*1.75} {1+y*1.6}h1.75v1.6h-1.75Z' for x,bits in enumerate(columns) for y in range(7) if bits&(1<<y))
    for level in range(5):
        name=f'marker_{i}_{level}'
        markers.append('R.drawable.'+name)
        vector(name,[(glyph,1)]+[(p,1 if j<level else .28) for j,p in enumerate(paths)])
with open('out/generated/RadioIds.java','a') as f:
    f.write(' final class Markers {static final int[] ids={'+','.join(markers)+'};}')
usb=[]
m_shape='M0 23V13H2L3.5 17L5 13H7V23H5V18L3.5 21L2 18V23Z'
two='M1 1H8V7H3V9H8V11H1V5H6V3H1Z'
for top in ['',two+g,three+g,four+g]:
    for n in range(7):
        name='usb_signal_'+str(len(usb))
        usb.append('R.drawable.'+name)
        bars=[(f'M{8+i*3.25} 23v-{3+i*2}h2.5v{3+i*2}Z',1 if i<n else .22) for i in range(5)]
        if n==6:bars=[('M11 17H21V19H11Z',1)]
        vector(name,[(m_shape,1)]+([(top,1)] if top else [])+bars)
with open('out/generated/RadioIds.java','a') as f:
    f.write(' final class UsbIcons {static final int[] ids={'+','.join(usb)+'};}')
