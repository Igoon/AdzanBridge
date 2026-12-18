import java.util.*;
import javax.tools.*;
import com.sun.source.util.*;
public class ParseAdzan {
 public static void main(String[] args)throws Exception {
  JavaCompiler c=ToolProvider.getSystemJavaCompiler();DiagnosticCollector<JavaFileObject> d=new DiagnosticCollector<>();
  try(StandardJavaFileManager fm=c.getStandardFileManager(d,null,null)){
   var task=(JavacTask)c.getTask(null,fm,d,List.of("-proc:none","-source","17"),null,fm.getJavaFileObjectsFromStrings(Arrays.asList(args)));
   task.parse();for(var x:d.getDiagnostics())if(x.getKind()==Diagnostic.Kind.ERROR)throw new RuntimeException(x.toString());
   System.out.println("{\"pass\":true,\"files\":"+args.length+",\"scope\":\"Java syntax parse only; Android SDK typecheck not run\"}");
  }
 }
}
