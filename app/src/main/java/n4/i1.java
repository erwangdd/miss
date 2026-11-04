package n4;

import java.net.URI;

/**
 * 原版 n4.i1 在本项目的等价实现（用于加载原版 libfyprotect.so 里的签名实现）。
 *
 * 原版这个类里全是 native 方法，实现在 libfyprotect.so 中，通过
 * JNI_OnLoad -> RegisterNatives 动态注册。但注册不是启动时一次性完成的：
 * 每个受保护的类都要在自己的 <clinit> 里调用
 *     com.xiao.jun.Frotect.classesInit0(id)
 * 告诉 native 层「我要用这个 id 了，把这个类上的 native 方法注册上」。
 *
 * n4.i1 的 id 是 17。少了这一句，调用 g() 就会抛
 *     UnsatisfiedLinkError: No implementation found for ... n4.i1.g(...)
 * 这正是最初的报错原因。
 *
 * 另外注意：原版 g() 内部会去调 bi.o.b(byte[], boolean) 做 MD5，
 * 所以 bi.o 也必须存在（它自己的 id 是 4，同样在 <clinit> 里注册）。
 */
public final class i1 implements okhttp3.Interceptor {

    public interface a {
        com.xiao.jun.bean.sys.k c();
    }

    public a a;

    static {
        // 必须放在 static 块里：类被首次使用时才注册 native，和原版一致。
        // 这里只能注册 n4.i1 这一个类，不能连带注册别的，否则会拉起
        // retrofit2 / Gson / ReactiveX 等一大堆用不到的依赖。
        com.xiao.jun.Frotect.classesInit0(17);
    }

    public i1(a aVar) {
        this.a = aVar;
    }

    public static native byte[] a(java.io.InputStream inputStream);

    public static native byte[] b(byte[] bArr);

    public static native String c(String str);

    public static native byte[] d(byte[] bArr, String str);

    public static native String e(byte[] bArr, String str);

    public static native byte[] h(byte[] bArr);

    public native String f(okhttp3.RequestBody requestBody);

    public native String g(URI uri, String str, String str2);

    @Override
    public native okhttp3.Response intercept(okhttp3.Interceptor.Chain chain);
}
