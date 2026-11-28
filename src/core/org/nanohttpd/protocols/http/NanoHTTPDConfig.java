/*
 * NanoHttpd-Core
 * Copyright (C) 2026 herve Girod
 * Redistribution and use in source and binary forms, with or without modification,
 * are permitted provided that the following conditions are met:
 * 
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 * 
 * 3. Neither the name of the nanohttpd nor the names of its contributors
 *    may be used to endorse or promote products derived from this software without
 *    specific prior written permission.
 * 
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED.
 * IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT,
 * INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING,
 * BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF
 * LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE
 * OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED
 * OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package org.nanohttpd.protocols.http;

/**
 * The NanoHttpd configuration.
 *
 * @since 2.3.2
 */
public class NanoHTTPDConfig {
   private static NanoHTTPDConfig config = null;
   private int tempfileWriteWaitTime = -1;
   private boolean writeOnTempFile = true;

   private NanoHTTPDConfig() {
   }

   public static NanoHTTPDConfig getInstance() {
      if (config == null) {
         config = new NanoHTTPDConfig();
      }
      return config;
   }
   
   public void setTempfileWriteWaitTime(int time) {
      this.tempfileWriteWaitTime = time;
   }
   
   public static int getTempfileWriteWaitTime() {
      getInstance();
      return config.tempfileWriteWaitTime;
   }
   
   public static boolean hasTempfileWriteWaitTime() {
      getInstance();
      return config.writeOnTempFile && config.tempfileWriteWaitTime > 0;
   }   
   
   public void setWriteOnTempFile(boolean write) {
      this.writeOnTempFile = write;
   }
   
   public static boolean isWritingOnTempFile() {
      getInstance();
      return config.writeOnTempFile;
   }      
}
