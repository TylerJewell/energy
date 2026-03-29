package com.example.drilling.api;

import akka.http.javadsl.model.HttpResponse;
import akka.javasdk.annotations.Acl;
import akka.javasdk.annotations.http.Get;
import akka.javasdk.annotations.http.HttpEndpoint;
import akka.javasdk.http.HttpResponses;

@HttpEndpoint("/")
@Acl(allow = @Acl.Matcher(principal = Acl.Principal.INTERNET))
public class StaticResourcesEndpoint {

    @Get("/")
    public HttpResponse index() {
        return HttpResponses.staticResource("index.html");
    }

    @Get("/styles.css")
    public HttpResponse styles() {
        return HttpResponses.staticResource("styles.css");
    }

    @Get("/app.js")
    public HttpResponse appJs() {
        return HttpResponses.staticResource("app.js");
    }

    @Get("/favicon.ico")
    public HttpResponse favicon() {
        return HttpResponses.staticResource("favicon.ico");
    }
}
