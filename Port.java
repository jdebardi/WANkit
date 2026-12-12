package com.jdebardi.wankit;

import java.io.*;
import java.util.concurrent.TimeUnit;

final class Port {
    // Fixed diagnostic script. No user or router strings are passed to the shell.
    static final String SCRIPT=
            "PATH=/system/bin:/system/xbin\n"+
            "export PATH\n"+
            "fail(){ echo \"WK:$1\"; exit 1; }\n"+
            "[ \"$(id -u)\" = 0 ] || fail root\n"+
            "found=\n"+
            "port=\n"+
            "for face in /sys/bus/usb/devices/*:*; do\n"+
            "  [ -r \"$face/bInterfaceNumber\" ] || continue\n"+
            "  [ \"$(cat \"$face/bInterfaceNumber\")\" = 02 ] || continue\n"+
            "  parent=$(dirname \"$(readlink -f \"$face\")\")\n"+
            "  [ \"$(cat \"$parent/idVendor\")\" = 2c7c ] || continue\n"+
            "  [ \"$(cat \"$parent/idProduct\")\" = 0125 ] || continue\n"+
            "  [ \"$(cat \"$face/bInterfaceClass\")\" = ff ] || continue\n"+
            "  [ \"$(cat \"$face/bInterfaceSubClass\")\" = 00 ] || continue\n"+
            "  [ \"$(cat \"$face/bInterfaceProtocol\")\" = 00 ] || continue\n"+
            "  [ -z \"$found\" ] || fail many\n"+
            "  found=yes\n"+
            "  if [ -L \"$face/driver\" ]; then echo \"WK:driver=$(basename \"$(readlink \"$face/driver\")\")\"; fi\n"+
            "  for tty in /sys/class/tty/ttyUSB*; do\n"+
            "    [ -e \"$tty/device\" ] || continue\n"+
            "    case \"$(readlink -f \"$tty/device\")/\" in\n"+
            "      \"$(readlink -f \"$face\")/\"*)\n"+
            "        [ -z \"$port\" ] || fail many\n"+
            "        port=/dev/$(basename \"$tty\");;\n"+
            "    esac\n"+
            "  done\n"+
            "done\n"+
            "[ -n \"$found\" ] || fail missing\n"+
            "[ -c \"$port\" ] || fail node\n"+
            "echo \"WK:port=$(basename \"$port\")\"\n"+
            "command -v stty >/dev/null || fail tools\n"+
            "command -v timeout >/dev/null || fail tools\n"+
            "if command -v fuser >/dev/null; then\n"+
            "  users=$(fuser \"$port\" 2>/dev/null); rc=$?\n"+
            "  [ \"$rc\" != 0 ] && [ -z \"$users\" ] || fail busy\n"+
            "  [ \"$rc\" = 1 ] || fail tools\n"+
            "elif command -v lsof >/dev/null; then\n"+
            "  files=$(lsof 2>/dev/null) || fail tools\n"+
            "  [ -n \"$files\" ] || fail tools\n"+
            "  case \"$files\" in *\"$port\"*) fail busy;; esac\n"+
            "  unset files\n"+
            "else fail tools\n"+
            "fi\n"+
            "exec 3<>\"$port\" || fail open\n"+
            "saved=$(stty -g <&3) || fail setup\n"+
            "trap 'stty \"$saved\" <&3; exec 3>&-' EXIT\n"+
            "stty raw -echo min 0 time 5 <&3 || fail setup\n"+
            "query(){\n"+
            "  printf '%s\\r' \"$1\" >&3 || fail write\n"+
            "  answer=$(timeout 3 head -c 1024 <&3 | tr -d '\\r')\n"+
            "  printf '%s\\n' \"$answer\" | grep -qx 'OK' || return 1\n"+
            "  case \"$1\" in\n"+
            "    AT+CSQ) printf '%s\\n' \"$answer\" | grep '^+CSQ:';;\n"+
            "    AT+QNWINFO) printf '%s\\n' \"$answer\" | grep '^+QNWINFO:';;\n"+
            "  esac\n"+
            "}\n"+
            "query AT || fail ack\n"+
            "echo WK:ok\n"+
            "query AT+CSQ\n"+
            "query AT+QNWINFO\n";
    static synchronized String run(int method){
        Process process=null;
        try{
            process=(method==0?new ProcessBuilder("su","-c",SCRIPT):
                new ProcessBuilder("su","0","/system/bin/sh","-c",SCRIPT))
                .redirectErrorStream(true).start();
            if(!process.waitFor(16,TimeUnit.SECONDS))return "Root test timed out.";
            StringBuilder result=new StringBuilder();
            try(BufferedReader in=new BufferedReader(new InputStreamReader(process.getInputStream()))){
                String line;
                while((line=in.readLine())!=null&&result.length()<4096)result.append(line).append('\n');
            }
            return parse(result.toString());
        }catch(Exception e){return "Root test unavailable. Check native su in Diagnostics.";}
        finally{if(process!=null&&process.isAlive())process.destroyForcibly();}
    }
    static String parse(String data){
        String info="",status="Root test failed. Check native su in Diagnostics.";
        for(String line:data.split("\n")){
            if(line.matches("WK:driver=[a-zA-Z0-9_-]{1,24}|WK:port=ttyUSB[0-9]{1,3}"))info+=line.substring(3)+" • ";
            switch(line){
                case "WK:missing":status="No matching Quectel interface visible in sysfs.";break;
                case "WK:many":status="Multiple matches. No port opened.";break;
                case "WK:node":status="No serial device exposed for interface 2.";break;
                case "WK:busy":status="Port in use. No commands sent.";break;
                case "WK:tools":status="Cannot check port safely with these system tools.";break;
                case "WK:setup":case "WK:open":case "WK:write":status="Serial port access failed.";break;
                case "WK:ack":status="No AT acknowledgement.";break;
                case "WK:ok":status="AT OK • "+UsbProfile.summary(data,data);break;
            }
        }
        return info+status;
    }
}
