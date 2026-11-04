package com.dox.dxo;

/**
 * 新增平台提交数据：字段与原版 com.xiao.jun.bean.sys.SubmitPlatformBean 完全一致（6 个）。
 * 原版是发给服务器的 JSON 实体，本项目没有服务器，只在本机内存里流转。
 */
public class SubmitPlatformBean {

    private String title;
    private String userName;
    private String passWord;
    private String url;
    private String download;
    /** 联系方式，选填 */
    private String contact;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getPassWord() {
        return passWord;
    }

    public void setPassWord(String passWord) {
        this.passWord = passWord;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public String getDownload() {
        return download;
    }

    public void setDownload(String download) {
        this.download = download;
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }
}
