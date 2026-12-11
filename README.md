# JSONata4Java #
This project provides an Open Source Java version of the JSONata project from https://jsonata.org

JSONata was created by Andrew Coleman to provide many of the features that XPath and XQuery provide for XML, except these capabilities apply to JSON-structured data. The JavaScript implementation is described at the following websites&colon;

* [JSONata main site](http://jsonata.org/)
* [Try JSONata -- experiment with commands](http://try.jsonata.org/)
* [JSONata Documentation](http://docs.jsonata.org/overview.html)
* [JavaScript JSONata github repository](https://github.com/jsonata-js/jsonata)

JSONata4Java is an attempt to port the jsonata.js 1.8.4 capabilities to Java 17. 
The easiest way to use this library is to include it as a dependency in your Maven pom.xml using these line&colon;
```
<dependency>
  <groupId>com.ibm.jsonata4java</groupId>
  <artifactId>JSONata4Java</artifactId>
  <version>3.0.0</version>
</dependency>
```

You can also opt to clone this repository using the command line below and build the jars yourself&colon;
```
git clone https://github.com/IBM/JSONata4Java.git
```

### Differences with JavaScript jsonata.org ###

The Java version uses ANTLR to build the parser for the language, and Java Objects are more tightly controlled that JavaScript Objects. Therefore, some things differ between the Java implementation and JavaScript implementation. For example:
 - we require functions to be called with their arguments, even if no arguments are being passed. This is because we differentiate a variable reference with no parentheses from a function that has parentheses. 
 - we require variables to begin with a letter or an underscore (but not a number) whereas jsonata.org allows variables to begin with numbers ([Issue 267](https://github.com/IBM/JSONata4Java/issues/267)).
 - Arrays hold JsonNode types so cannot hold references to functions, whereas jsonata.org can manage function references within an array ([Issue 268](https://github.com/IBM/JSONata4Java/issues/268)).  

### Java 17 Version needed for new Antlr 4.13.1 (Also updated project file to Eclipse 2025-09)

The code was created using IBM Semeru Runtime Open Edition 17.0.8.1 (build 17.0.8.1+1). You can import the project into Eclipse 2025-06 or newer. This is to allow the newer version of ANTLR to generate necessary code from the g4 file defining the language.  You can download the Java JDK 17 from https://developer.ibm.com/languages/java/semeru-runtimes/downloads/?license=IBM 


### Building the jar files

To build the code, 
you'll want to right click on the project and select Maven / Update Project to ensure the dependencies are available, then 
you can right click on the pom.xml file and select **Run as... / Maven build...** then fill in clean install as the goals&colon;
**clean install** as shown below&colon;

![Launcher Image](./images/Launcher.png)

Alternatively, you can run from the command line in the JSONata4Java directory&colon;  
`mvn clean install -Dgpg.skip`

Note: to build and deploy the jars to Maven Central you need to use a command like&colon;  
`mvn clean install deploy -Prelease`

Once you have run the launcher, you can find the jar files in the /target directory. There are two&colon;
* **JSONata4Java-3.0.0-jar-with-dependencies.jar** (thinks includes dependent jar files)
* **JSONata4Java-3.0.0.jar** (only the JSONata4Java code)

The com.api.jsonata4java.Tester program enables you to enter an expression and run it 
against the same JSON as is used at the https://try.jsonata.org site. You can also 
provide a fully qualified filename of a JSON file on the command line to test expressions 
against your own data.

There is a tester.sh you can run in the project to enable you to test expressions 
against the same JSON as is used at the https://try.jsonata.org site.


### Fixes ###
Issue 401 fixed a problem where we didn't allow ArrayContext types as argument 1 for max

Issue 366 fixed a problem where the less than and greater than fields for sorting were interpreted the opposite from jsonata  

Issue 313 fixed a problem with duplicates in the spread function

Issue 167 to add Synced suffixed evaluation methods to allow people running 
in a multi-threaded environment to use evaluateSynced, etc. The non-Synced 
methods are not thread-safe.

Issue 260 to add support for timeoutMS and maxDepth to the evaluate methods in Expression.

### Evaluating expressions you do not trust ###
An expression can recurse, loop or build large values. When the expressions come from users:
* evaluate with a timeout and a maximum depth (`evaluate(rootContext, timeoutMS, maxDepth)`, or `timeboxExpression(timeoutMS, maxDepth)` before `evaluate`); the timeout also stops long-running regular expression matches
* or set JVM-wide defaults that apply to every evaluation not given its own limits: `EvaluationLimits.setDefaultTimeout(timeoutMS)` and `EvaluationLimits.setDefaultMaxDepth(maxDepth)` (both off unless set)
* lower the maximum length of the strings an evaluation can create with `EvaluationLimits.setMaxStringLength(...)`. The default, 536,870,888 characters, matches the limit of the V8 JavaScript engine and can exceed the heap of a small JVM.
* set a maximum length for the arrays an evaluation builds with `EvaluationLimits.setMaxArrayLength(...)` (unlimited unless set)

`EvaluationLimits` is in `com.api.jsonata4java.expressions.utils`; its settings apply to the whole JVM. These limits bound the common ways an expression can grow values quickly, but not the total memory an evaluation uses: run expressions you do not trust in a JVM with a heap you can afford to lose.

### New Feature for Version 2.5.0 ###
Fixed signature checking to allow for functions (see Issue #307)

### New Feature for Version 2.4.9 ###
The $number function was updated to allow strings with 0x, 0o, 0b prefixes for hexadecimal, octal, and binary conversions. The value returned can handle long values.

### New Feature for Version 2.4 ###
A new function for $fromMillisZoned has been added to allow passing a Timezone string as the 3rd parameter.
We support now a simple version of JSONata's Order-by operator (see https://docs.jsonata.org/path-operators#---order-by).

### New Features for Version 2 ###
Many thanks to **Martin Bluemel** for adding these new features&colon;  

**Improved Chaining**&colon;
JSONata4Java basically does support function chaining now. However, it does not yet 
support the "function name only" syntax for function chaining (the one without parentheses). 
So we recommend using a syntax like below&colon;

```
$map(Customer, function($v, $i, $a) { $v ~> $uppercase() ~> $trim() } )
```
rather than  
```
$map(Customer, function($v, $i, $a) { $v ~> $uppercase ~> $trim } )
```
for the JSON%&colon;
```
{
  "Customer": [
    "    paul   ",
    "  berverly     "
  ]
}
```

**Parent Operator (%)**&colon;  
JSONata4Java now supports the parent (%) operator. This allows 
references to parents in the path. See [jsonata docs for % Parent Operator](https://docs.jsonata.org/path-operators#-parent) 
for details.

**Tester UI**&colon;  
In addition to the command line based tester we provide also a JSONata Tester UI app based on Java Swing.
Start the app by running class `com.api.jsonata4java.testerui.TesterUI` from the IDE of your choice
or use the start wrapper script testerui.sh (or testerui.cmd on Windows).

Basically it works quite similar to the JSONata Exerciser. This way you can test any JSONata mapping interactively
against JSONata4Java.

![JSONata Tester UI app Image](./images/JSONataTesterUI.png)


**Regular Expressions**&colon;

Since version 2.0.0 we support regular expression arguments of the form `/<regular expression pattern>/` for functions&colon;  
- $contains()
- $replace()
- $split()
- $match()

There are only few differences to regular expressions in original JSONata due to the fact
that in JSONata4Java we use different parser technology and we use the original Java regular expression implementation.

- we do not support regular expressions patterns containing any white space character.  
  Please use escaped forms&colon; **\s \t \n** instead. This will be compatible to original JSONata.

- in function $replace() the behavior of capturing group replacements differs slightly from original JSONata&colon;
    - we support more than 9 capturing groups.
    - like original JSONata we support escaping $ with $$ in the replacement text but
      if you want to have a $ at the end of your replacement string you have to escape it explicitly in JSONata4Java&colon;  For 
        example&colon;  
      Original JSONata evaluates `$replace("abcdefghijklmno", /(ijk)/, "$x$")` to `"abcdefgh$x$lmno"`  
      In JSONata4Java you should write `$replace("abcdefghijklmno", /(ijk)/, "$x$$")` to `"abcdefgh$x$lmno"`
      in order to achieve the same - which is compatible to original JSONata anyway. 
  k
**Please note&colon;** that in JSONata4Java <= 1.7.9 we already provided (non documented) regular expressions support for functions&colon;
- $replace()
- $split()
- $match()
  
when using a pattern argument written in form `"<pattern>"` or `'<pattern>'` containing a regular expression.
Since version 2.0.0 you have to convert such arguments into syntax `/<pattern>/`.  For 
example&colon;  
`$replace("foo bar", "fo.*ar", "Foo Bar")`  
would have to be converted into  
`$replace("foo bar", /fo.*ar/, "Foo Bar")` in order to provide the same result.  

### Using JSONata4Java APIs ###
The API's to embed JSONata execution in your code are simple. The code below is copied from the Test utility, and uses the 
jackson core ObjectMapper to parse a JSON formatted String into a JsonNode object. The dependency for the 
jackson core is below\&colon;

``` 
<dependency>
   <groupId>com.fasterxml.jackson.core</groupId>
   <artifactId>jackson-databind</artifactId>
   <version>2.9.8</version>
</dependency>
```

Here is example code to parse and execute an expression against an object (jsonObj) created from 
a JSON String.

```
package com.api.jsonata4java;

import java.io.IOException;

import com.api.jsonata4java.expressions.EvaluateException;
import com.api.jsonata4java.expressions.EvaluateRuntimeException;
import com.api.jsonata4java.expressions.Expressions;
import com.api.jsonata4java.expressions.ParseException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Test {

   public static void main(String[\] args) {
      Expressions expr = null;
      ObjectMapper mapper = new ObjectMapper();
      JsonNode jsonObj = null;
      String json = "{ \"a\":1, \"b\":2, \"c\":[1,2,3,4,5] }";
      String expression = "$sum(c)";
      try {
         jsonObj = mapper.readTree(json);
      } catch (IOException e1) {
         e1.printStackTrace();
      }

      try {
         System.out.println("Using JSON:\n" + mapper.writerWithDefaultPrettyPrinter().writeValueAsString(jsonObj));
         System.out.println("expression=" + expression);
         expr = Expressions.parse(expression);
      } catch (ParseException e) {
         System.err.println(e.getLocalizedMessage());
      } catch (EvaluateRuntimeException ere) {
         System.out.println(ere.getLocalizedMessage());
      } catch (JsonProcessingException e) {
         e.printStackTrace();
      }
      try {
         System.out.println("evaluate returns:");
         JsonNode result = expr.evaluate(jsonObj);
         if (result == null) {
            System.out.println("** no match **");
         } else {
            System.out.println("" + mapper.writerWithDefaultPrettyPrinter().writeValueAsString(result));
         }
      } catch (EvaluateException | JsonProcessingException e) {
         System.err.println(e.getLocalizedMessage());
      }
   }
}

```

The expression is text describing access to, and manipulation of JSON-structured data. 
In this case we are getting the value of the "c" variable and summing up its array values.
JSONata is very powerful, allowing many built in functions as described at the http://docs.jsonata.org/overview.html site.
 
We begin by parsing the expression to ensure there are no syntax errors. 
If the content parses correctly, you can then execute the parsed expression (expr) 
against the jsonObj object. 

When you run the Test program above, you will see&colon;

```
Using JSON:
{
  "a" : 1,
  "b" : 2,
  "c" : [ 1, 2, 3, 4, 5 ]
}
expression=$sum(c)
evaluate returns:
15
```

Running this in the https://try.jsonata.org we get&colon;

![TryImage](./images/TryJsonata.png)

The various functions and syntax for the expression are documented at https://docs.jsonata.org/overview.html 

* Short, 5 minute youtube video here&colon; https://www.youtube.com/watch?v=ZBaK40rtIBM
* Medium, 27 minute youtube video here&colon; https://www.youtube.com/watch?v=TDWf6R8aqDo
* Long, 1 hour presentation here&colon; https://www.youtube.com/watch?v=ZRtlkIj0uDY

This initial release of JSONata4Java has attempted to cover the large majority of features described in the JSONata documentation.

### Current Limitations&colon;
There are a few functions that have not been implemented&colon;

From&colon; https://docs.jsonata.org/control-operators we did not implement&colon;
* ... ~> | ... | ...| (Transform)

There are some jsonata.org 1.8.4 tests that we skip because we fail on them in the AgnosticTestSuite.java.

