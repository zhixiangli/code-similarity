/**
 *
 */
package com.zhixiangli.code.similarity.common;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * @author lizhixiang
 *
 */
public class CodeUtilsTest {

    @Test
    public void testRemoveBlank() {
        final String a = "/**\n" + "\t * @throws java.lang.Exception\n" + "\t */\n" + "\t@BeforeClass\n"
                + "\tpublic static void setUpBeforeClass() throws Exception {\n" + "\t}\n"
                + "//something !@#$%^&*()_+~{}:\"<>?\n" + "\t/**\n" + "\t * @throws java.lang.Exception\n" + "\t */\n"
                + "\t@AfterClass\n" + "\tpublic static void tearDownAfterClass() throws Exception {\n" + "\t}\n";
        final String b =
                "/***@throwsjava.lang.Exception*/@BeforeClasspublicstaticvoidsetUpBeforeClass()throwsException{}//something!@#$%^&*()_+~{}:\"<>?/***@throwsjava.lang.Exception*/@AfterClasspublicstaticvoidtearDownAfterClass()throwsException{}";
        assertEquals(b, CodeUtils.removeBlank(a));
        assertEquals("a\uD83D\uDE00b", CodeUtils.removeBlank("a \uD83D\uDE00 b"));
        assertNull(CodeUtils.removeBlank(null));
        assertEquals("", CodeUtils.removeBlank(""));
    }

    @Test
    public void testRemoveComment() {
        final String a = "/**\n" + "\t * @throws java.lang.Exception\n" + "\t */\n" + "\t@BeforeClass\n"
                + "\tpublic static void setUpBeforeClass() throws Exception {\n" + "\t}\n"
                + "//something !@#$%^&*()_+~{}:\"<>?\n" + "\t/**\n" + "\t * @throws java.lang.Exception\n" + "\t */\n"
                + "\t@AfterClass\n" + "\tpublic static void tearDownAfterClass() throws Exception {\n" + "\t}\n";
        final String b = " \n" + "\t@BeforeClass\n" + "\tpublic static void setUpBeforeClass() throws Exception {\n"
                + "\t}\n" + "\n" + "\t \n" + "\t@AfterClass\n"
                + "\tpublic static void tearDownAfterClass() throws Exception {\n" + "\t}\n";
        assertEquals(b, CodeUtils.removeComments(a));
    }

    @Test
    public void testRemoveCommentsEdgeCases() {
        assertNull(CodeUtils.removeComments(null));
        assertEquals("", CodeUtils.removeComments(""));
        assertNull(CodeUtils.removeBlockComments(null));
        assertEquals("", CodeUtils.removeBlockComments(""));
        assertNull(CodeUtils.removeSingleLineComments(null));
        assertEquals("", CodeUtils.removeSingleLineComments(""));

        assertEquals("String s = \"https://example.com\";",
                CodeUtils.removeComments("String s = \"https://example.com\";"));
        assertEquals("String s = \"a\\\"//b\";",
                CodeUtils.removeComments("String s = \"a\\\"//b\";"));
        assertEquals("\"\\\\\"",
                CodeUtils.removeComments("\"\\\\\"//x"));
        assertEquals("String s = \"\\\"//x\";",
                CodeUtils.removeComments("String s = \"\\\"//x\";"));
        assertEquals("char c = '/'; char q = '\\'';",
                CodeUtils.removeComments("char c = '/'; char q = '\\'';"));

        assertEquals("\nint x=1;", CodeUtils.removeComments("// /*\nint x=1;"));
        assertEquals("\nint x=1;", CodeUtils.removeComments("// */\nint x=1;"));
        assertEquals(" int x=1;", CodeUtils.removeComments("/*/ not closed */int x=1;"));
        assertEquals(" ", CodeUtils.removeComments("/*/"));
        assertEquals(" ", CodeUtils.removeComments("/**/"));
        assertEquals(" int x=1;", CodeUtils.removeComments("/* outer /* inner */int x=1;"));
        assertEquals("int x = 1; */", CodeUtils.removeComments("int x = 1; */"));

        assertEquals("int x", CodeUtils.removeComments("int/*c*/x"));
        assertEquals("foo\nbar", CodeUtils.removeComments("foo//c\nbar"));
        assertEquals("foo\r\nbar", CodeUtils.removeComments("foo//c\r\nbar"));
        assertEquals("foo", CodeUtils.removeComments("foo//c"));

        assertEquals("// /*\nint x=1;", CodeUtils.removeBlockComments("// /*\nint x=1;"));
        assertEquals("/* // */\nint x=1;", CodeUtils.removeSingleLineComments("/* // */\nint x=1;"));
    }
}
