# History

## Version 2.3.2
 - Switch to the github repo, of nanohttpd (https://github.com/NanoHttpd/nanohttpd). Nopte that the packages have changed in this version
 - Reapply the fix for the getHostName method in the HTTPSession code in the new version
 - Reapply the fix for theuriResource which could be null in some cases if the address was incorrectly set by the client of the library
 - Handle the mime type outside of the META-INF directory
 - Emit more specific error message if a temp file can not be deleted
 - Try to avoid cases where a temp file could not be deleted
 - Add a configuration class which allows to configure if temporary files are created and how much time to wait before delete the temporary files

## Version 2.3.1.1
 - Replace the getHostName in the HTTPSession code because it could lead to huge latency
 - Fix a bug in the library where the uriResource would be null in some cases if the address is incorrectly set by the client of the library