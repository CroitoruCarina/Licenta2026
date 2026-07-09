package com.licenta.securecommerce.filter;

import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;

import java.io.*;

public class CachedBodyHttpServletRequest extends HttpServletRequestWrapper {

    private final byte[] cachedBody; //campul unde se tine copia cererii sub forma bruta, octeti.

    //constructor
    public CachedBodyHttpServletRequest(HttpServletRequest request) throws IOException {
        super(request); //cheama constructorul clasei parinte
        this.cachedBody = request.getInputStream().readAllBytes();
    }

    @Override //se suprascrie metoda prin care altcineva cere body-ul HTTP, se returneaza un flux nou construit peste copia cachedBody
    public ServletInputStream getInputStream() { //body-ul ca flux de octeti
        return new ServletInputStream() {
            private final InputStream delegate = new ByteArrayInputStream(cachedBody);//transf sirul de octeti salvat inapoi intr-un flux care poate fi citit.

            @Override
            public int read() throws IOException { //urm octet din copie
                return delegate.read();
            }

            @Override
            public boolean isFinished() {
                try {
                    return delegate.available() == 0;
                }
                catch (IOException e) {
                    return true;
                }
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setReadListener(ReadListener listener) {
            }
        };
    }

    @Override
    public BufferedReader getReader() { //body-ul ca text
        return new BufferedReader(new InputStreamReader(getInputStream()));
    }

    public String getBody() { //corpul cererii HTTP ca text simplu
        return new String(cachedBody);
    }
}