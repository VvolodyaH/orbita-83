package it.orbita.terminal;
final class Qwen{
 static {System.loadLibrary("extract");}
 static native void interrupt(boolean flag);
 static native byte[] message(byte[] input);
 static native boolean load(String path,int threads);
 static native byte[] run(byte[] input,boolean roles);
 static native void close();
}
