package com.xiao.jun;

/**
 * 原版 com.xiao.jun.Frotect（注意原版就是拼错成 Frotect，少了个 P）。
 *
 * libfyprotect.so 的 JNI_OnLoad 一进来就 FindClass("com/xiao/jun/Frotect")
 * 并把这个唯一的方法注册成 native。类不存在的话 RegisterNatives 会带着
 * pending exception 失败，进程直接 SIGABRT。
 *
 * 它在原版里的作用：各个被保护的类在自己的 <clinit> 里调用
 * Frotect.classesInit0(id)，告诉 native 层“我现在要用了，把这个 id
 * 对应的类上的 native 方法注册上”。
 *
 * 已实测的 id 对应关系：
 *   1  = com.xiao.jun.util.encrypt.StringEncoding
 *   2  = r1.a
 *   4  = bi.o
 *   6  = h4.a
 *   8  = g4.b
 *   9  = ch.h
 *   10 = bi.d
 *   11 = n4.h1
 *   12 = com.xiao.jun.ui.login.LoginFragment
 *   13 = fi.f
 *   15 = com.xiao.jun.service.ForegroundService
 *   16 = h4.a$b
 *   17 = n4.i1
 */
public final class Frotect {

    public static native void classesInit0(int id);
}
