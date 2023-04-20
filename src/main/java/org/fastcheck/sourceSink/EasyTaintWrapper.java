package org.fastcheck.sourceSink;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import soot.Scene;
import soot.SootClass;
import soot.SootMethod;

import java.io.*;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class EasyTaintWrapper {
    private final Logger logger = LoggerFactory.getLogger(getClass());
    private final Map<String, Set<String>> classList;
    private final Map<String, Set<String>> excludeList;
    private final Map<String, Set<String>> killList;
    private final Set<String> includeList;
    
    public enum MethodWrapType {
        /**
         * This method can create a new taint
         */
        CreateTaint,
        /**
         * This method can kill a taint
         */
        KillTaint,
        /**
         * This method has been explicitly excluded from taint wrapping, i.e., it
         * neither creates nor kills taints even if the same method in the parent class
         * or an interfaces does.
         */
        Exclude,
        /**
         * This method has not been named in the taint wrapper configuration
         */
        NotRegistered
    }

    private boolean alwaysModelEqualsHashCode = true;

    private LoadingCache<SootMethod, MethodWrapType> methodWrapCache = CacheBuilder.newBuilder()
            .build(new CacheLoader<SootMethod, MethodWrapType>() {
                @Override
                public MethodWrapType load(SootMethod arg0) throws Exception {
                    return getMethodWrapType(arg0.getSubSignature(), arg0.getDeclaringClass());
                }
            });

    public MethodWrapType getMethodWrapType(SootMethod method){
        return methodWrapCache.getUnchecked(method);
    }

    public static EasyTaintWrapper getDefault() throws IOException {
        InputStream is = null;
        File f = new File("src/main/resources/EasyTaintWrapperSource.txt");
        if (f.exists())
            is = Files.newInputStream(f.toPath());
        else
            throw new IOException("未找到包装器配置文件");
        return new EasyTaintWrapper(is);
    }

    public EasyTaintWrapper(InputStream stream) throws IOException {
        this(new InputStreamReader(stream));
    }

    public EasyTaintWrapper(Reader reader) throws IOException {
        BufferedReader bufReader = new BufferedReader(reader);
        try {
            String line = bufReader.readLine();
            List<String> methodList = new LinkedList<String>();
            List<String> excludeList = new LinkedList<String>();
            List<String> killList = new LinkedList<String>();
            this.includeList = new HashSet<String>();
            while (line != null) {
                if (!line.isEmpty() && !line.startsWith("#"))
                    if (line.startsWith("~"))
                        excludeList.add(line.substring(1));
                    else if (line.startsWith("-"))
                        killList.add(line.substring(1));
                    else if (line.startsWith("^"))
                        includeList.add(line.substring(1));
                    else
                        methodList.add(line);
                line = bufReader.readLine();
            }
            this.classList = parseClassNames(methodList, true);
            this.excludeList = parseClassNames(excludeList, true);
            this.killList = parseClassNames(killList, true);
            logger.info("Loaded wrapper entries for {} classes and {} exclusions.", classList.size(),
                    excludeList.size());
        } finally {
            bufReader.close();
        }
    }

    public HashMap<String, Set<String>> parseClassNames(Collection<String> methods, boolean subSignature) {
        HashMap<String, Set<String>> result = new HashMap<String, Set<String>>();
        Pattern pattern = Pattern.compile("^\\s*<(.*?):\\s*(.*?)>\\s*$");
        for (String parseString : methods) {
            // parse className:
            String className = "";
            Matcher matcher = pattern.matcher(parseString);
            if (matcher.find()) {
                className = matcher.group(1);
                String params = "";
                if (subSignature)
                    params = matcher.group(2);
                else
                    params = parseString;

                if (result.containsKey(className))
                    result.get(className).add(params);
                else {
                    Set<String> methodList = new HashSet<String>();
                    methodList.add(params);
                    result.put(className, methodList);
                }
            }
        }
        return result;
    }

    /**
     * Checks whether at least one method in the given class is registered in the
     * taint wrapper
     *
     * @param parentClass   The class to check
     * @param newTaints     Check the list for creating new taints
     * @param killTaints    Check the list for killing taints
     * @param excludeTaints Check the list for excluding taints
     * @return True if at least one method of the given class has been registered
     *         with the taint wrapper, otherwise
     */
    public boolean hasWrappedMethodsForClass(SootClass parentClass, boolean newTaints, boolean killTaints,
                                              boolean excludeTaints) {
        if (newTaints && classList.containsKey(parentClass.getName()))
            return true;
        if (excludeTaints && excludeList.containsKey(parentClass.getName()))
            return true;
        if (killTaints && killList.containsKey(parentClass.getName()))
            return true;
        return false;
    }

    /**
     * Gets the type of action the taint wrapper shall perform on a given method
     *
     * @param subSig      The subsignature of the method to look for
     * @param parentClass The parent class in which to start looking
     * @return The type of action to be performed on the given method
     */
    private MethodWrapType getMethodWrapType(String subSig, SootClass parentClass) {
        // If this is not one of the supported classes, we skip it
        boolean isSupported = false;
        for (String supportedClass : this.includeList)
            if (parentClass.getName().startsWith(supportedClass)) {
                isSupported = true;
                break;
            }

        // Do we always model equals() and hashCode()?
//        if (alwaysModelEqualsHashCode
//                && (subSig.equals("boolean equals(java.lang.Object)") || subSig.equals("int hashCode()")))
//            return MethodWrapType.CreateTaint;

        // Do not process unsupported classes
        if (!isSupported)
            return MethodWrapType.NotRegistered;

        if (parentClass.isInterface())
            return getInterfaceWrapType(subSig, parentClass);
        else {
            // We have to walk up the hierarchy to also include all methods
            // registered for superclasses
            List<SootClass> superclasses = Scene.v().getActiveHierarchy().getSuperclassesOfIncluding(parentClass);
            for (SootClass sclass : superclasses) {
                MethodWrapType wtClass = getMethodWrapTypeDirect(sclass.getName(), subSig);
                if (wtClass != MethodWrapType.NotRegistered)
                    return wtClass;

                for (SootClass ifc : sclass.getInterfaces()) {
                    MethodWrapType wtIface = getInterfaceWrapType(subSig, ifc);
                    if (wtIface != MethodWrapType.NotRegistered)
                        return wtIface;
                }
            }
        }

        return MethodWrapType.NotRegistered;
    }

    /**
     * Checks whether the taint wrapper has an entry for the given combination of
     * class/interface and method subsignature. This method does not take the
     * hierarchy into account.
     *
     * @param className    The name of the class to look for
     * @param subSignature The method subsignature to look for
     * @return The type of wrapping if the taint wrapper has been configured with
     *         the given class or interface name and method subsignature, otherwise
     *         NotRegistered.
     */
    private MethodWrapType getMethodWrapTypeDirect(String className, String subSignature) {
        if (alwaysModelEqualsHashCode
                && (subSignature.equals("boolean equals(java.lang.Object)")
                || subSignature.equals("int hashCode()")
                || subSignature.equals("java.lang.String toString()")))
            return MethodWrapType.CreateTaint;

        Set<String> cEntries = classList.get(className);
        Set<String> eEntries = excludeList.get(className);
        Set<String> kEntries = killList.get(className);

        if (cEntries != null && cEntries.contains(subSignature))
            return MethodWrapType.CreateTaint;
        if (eEntries != null && eEntries.contains(subSignature))
            return MethodWrapType.Exclude;
        if (kEntries != null && kEntries.contains(subSignature))
            return MethodWrapType.KillTaint;
        return MethodWrapType.NotRegistered;
    }

    /**
     * Checks whether the taint wrapper has been configured for the given method in
     * the given interface or one of its parent interfaces.
     *
     * @param subSig The method subsignature to look for
     * @param ifc    The interface where to start the search
     * @return The configured type of wrapping if the given method is implemented in
     *         the given interface or one of its super interfaces, otherwise
     *         NotRegistered
     */
    private MethodWrapType getInterfaceWrapType(String subSig, SootClass ifc) {
        if (ifc.isPhantom())
            return getMethodWrapTypeDirect(ifc.getName(), subSig);

        assert ifc.isInterface() : "Class " + ifc.getName() + " is not an interface, though returned "
                + "by getInterfaces().";
        for (SootClass pifc : Scene.v().getActiveHierarchy().getSuperinterfacesOfIncluding(ifc)) {
            MethodWrapType wt = getMethodWrapTypeDirect(pifc.getName(), subSig);
            if (wt != MethodWrapType.NotRegistered)
                return wt;
        }
        return MethodWrapType.NotRegistered;
    }
}
