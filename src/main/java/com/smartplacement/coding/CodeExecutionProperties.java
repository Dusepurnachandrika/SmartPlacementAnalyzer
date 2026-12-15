package com.smartplacement.coding;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.coding.execution")
public class CodeExecutionProperties {

    private boolean enabled = true;

    private String pistonBaseUrl = "http://localhost:2000";

    private boolean pistonMtlsRequired;

    private String pistonTrustStorePath = "";

    private String pistonTrustStorePassword = "";

    private String pistonTrustStoreType = "PKCS12";

    private String pistonKeyStorePath = "";

    private String pistonKeyStorePassword = "";

    private String pistonKeyPassword = "";

    private String pistonKeyStoreType = "PKCS12";

    @Min(100)
    @Max(10_000)
    private int connectTimeoutMs = 1_000;

    @Min(100)
    @Max(30_000)
    private int responseTimeoutMs = 15_000;

    @Min(100)
    @Max(20_000)
    private int compileTimeoutMs = 10_000;

    @Min(100)
    @Max(3_000)
    private int runTimeoutMs = 3_000;

    @Min(16)
    @Max(512)
    private int compileMemoryLimitMb = 512;

    @Min(16)
    @Max(256)
    private int runMemoryLimitMb = 128;

    @Min(256)
    @Max(65_536)
    private int maxOutputCharacters = 16_384;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getPistonBaseUrl() {
        return pistonBaseUrl;
    }

    public void setPistonBaseUrl(String pistonBaseUrl) {
        this.pistonBaseUrl = pistonBaseUrl;
    }

    public boolean isPistonMtlsRequired() {
        return pistonMtlsRequired;
    }

    public void setPistonMtlsRequired(boolean pistonMtlsRequired) {
        this.pistonMtlsRequired = pistonMtlsRequired;
    }

    public String getPistonTrustStorePath() {
        return pistonTrustStorePath;
    }

    public void setPistonTrustStorePath(String pistonTrustStorePath) {
        this.pistonTrustStorePath = pistonTrustStorePath;
    }

    public String getPistonTrustStorePassword() {
        return pistonTrustStorePassword;
    }

    public void setPistonTrustStorePassword(String pistonTrustStorePassword) {
        this.pistonTrustStorePassword = pistonTrustStorePassword;
    }

    public String getPistonTrustStoreType() {
        return pistonTrustStoreType;
    }

    public void setPistonTrustStoreType(String pistonTrustStoreType) {
        this.pistonTrustStoreType = pistonTrustStoreType;
    }

    public String getPistonKeyStorePath() {
        return pistonKeyStorePath;
    }

    public void setPistonKeyStorePath(String pistonKeyStorePath) {
        this.pistonKeyStorePath = pistonKeyStorePath;
    }

    public String getPistonKeyStorePassword() {
        return pistonKeyStorePassword;
    }

    public void setPistonKeyStorePassword(String pistonKeyStorePassword) {
        this.pistonKeyStorePassword = pistonKeyStorePassword;
    }

    public String getPistonKeyPassword() {
        return pistonKeyPassword;
    }

    public void setPistonKeyPassword(String pistonKeyPassword) {
        this.pistonKeyPassword = pistonKeyPassword;
    }

    public String getPistonKeyStoreType() {
        return pistonKeyStoreType;
    }

    public void setPistonKeyStoreType(String pistonKeyStoreType) {
        this.pistonKeyStoreType = pistonKeyStoreType;
    }

    public int getConnectTimeoutMs() {
        return connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }

    public int getResponseTimeoutMs() {
        return responseTimeoutMs;
    }

    public void setResponseTimeoutMs(int responseTimeoutMs) {
        this.responseTimeoutMs = responseTimeoutMs;
    }

    public int getCompileTimeoutMs() {
        return compileTimeoutMs;
    }

    public void setCompileTimeoutMs(int compileTimeoutMs) {
        this.compileTimeoutMs = compileTimeoutMs;
    }

    public int getRunTimeoutMs() {
        return runTimeoutMs;
    }

    public void setRunTimeoutMs(int runTimeoutMs) {
        this.runTimeoutMs = runTimeoutMs;
    }

    public int getCompileMemoryLimitMb() {
        return compileMemoryLimitMb;
    }

    public void setCompileMemoryLimitMb(int compileMemoryLimitMb) {
        this.compileMemoryLimitMb = compileMemoryLimitMb;
    }

    public int getRunMemoryLimitMb() {
        return runMemoryLimitMb;
    }

    public void setRunMemoryLimitMb(int runMemoryLimitMb) {
        this.runMemoryLimitMb = runMemoryLimitMb;
    }

    public int getMaxOutputCharacters() {
        return maxOutputCharacters;
    }

    public void setMaxOutputCharacters(int maxOutputCharacters) {
        this.maxOutputCharacters = maxOutputCharacters;
    }
}
