package com.pena.community.service;

import org.springframework.boot.*;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile({"demo","render"})
public class DemoData implements ApplicationRunner {
    @org.springframework.beans.factory.annotation.Autowired private org.springframework.core.env.Environment environment;
    private boolean online(){ return environment.matchesProfiles("render"); }
    private final JdbcTemplate db;
    private final BCryptPasswordEncoder encoder;
    public DemoData(JdbcTemplate db, BCryptPasswordEncoder encoder){
        this.db=db;
        this.encoder=encoder;
    }
    private long last(String table){
        return db.queryForObject("select max(id) from "+table,Long.class);
    }

    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        try(var connection=db.getDataSource().getConnection()){
            String expected=java.nio.file.Path.of("data/exam-demo-zh").toAbsolutePath().normalize().toString().replace('\\','/');
            if(online()){
                if(!"jdbc:h2:mem:publicdemo".equals(connection.getMetaData().getURL())) throw new IllegalStateException("Public demo database only");
            } else if(!connection.getMetaData().getURL().replace('\\','/').equalsIgnoreCase("jdbc:h2:file:./data/exam-demo-zh")
               && !("jdbc:h2:file:"+expected).equalsIgnoreCase(connection.getMetaData().getURL().replace('\\','/')))
                throw new IllegalStateException("Demo database only");
        }
        if(db.queryForObject("select count(*) from users",Long.class)==0) seed();
        seedLibrary();
        updateSearchExample();
        if(db.queryForObject("select count(*) from settings where setting_key='photoTranslations2'",Integer.class)>0)return;
        var originals=new java.util.ArrayList<>(notes.lines().toList());
        resource("library.txt").lines().map(line->{ String[] f=line.split("[|]"); return f[2]+"|"+f[1]+"|"+f[3]; }).forEach(originals::add);
        var translations=resource("translations.txt").lines().toList();
        String[] languages={"tk","en","ru"};
        for(int i=0;i<originals.size();i++){
            String[] source=originals.get(i).split("[|]");
            var articles=db.queryForList("""
                select a.id from knowledge_articles a join users u on u.id=a.author_id
                where a.title=? and a.content=? and a.tags=? and u.email like '%@demo.test'
                """,Long.class,source[0],source[2],source[1]);
            if(articles.size()!=1)continue;
            long id=articles.get(0);
            String[] text=translations.get(i).split("[|]");
            for(int k=0;k<3;k++)
                db.update("merge into article_texts(article_id,lang,title,content,tags) key(article_id,lang) values(?,?,?,?,?)",
                    id,languages[k],text[2*k],text[2*k+1],text[6+k]);
            var old=db.queryForList("select payload from media where article_id=? and kind='cover' and mime='image/png'",byte[].class,id);
            if(!old.isEmpty() && java.util.Arrays.equals(old.get(0),new org.springframework.core.io.ClassPathResource("illustrations/"+i+".png").getContentAsByteArray())){
                db.update("update media set mime='image/jpeg',payload=? where article_id=? and kind='cover'",photo(i),id);
            }
        }
        db.update("insert into settings(setting_key,enabled) values('photoTranslations2',true)");
    }

    private void updateSearchExample() throws java.io.IOException {
        // Only migrate the original, unedited demo article. Preserve its ID and feedback.
        var ids=db.queryForList("""
            select a.id from knowledge_articles a join users u on u.id=a.author_id
            where a.title=? and a.content=? and a.tags=? and a.category='Technology'
            and a.rich is null and u.email like '%@demo.test'
            """,Long.class,"循环如何减少重复代码？","假设要计算一周的阅读总时长。先把总数设为零，再依次取出七天的数据累加。把天数改为三十时，只需更换输入数据，求和步骤保持不变。","编程");
        if(ids.size()!=1)return;
        long id=ids.get(0);
        var row=resource("library.txt").lines().filter(s->s.startsWith("Technology|网页开发|网站如何实时显示搜索建议？|")).findFirst().orElseThrow().split("[|]");
        db.update("update knowledge_articles set tags=?,title=?,content=? where id=?",row[1],row[2],row[3],id);
        var text=resource("translations.txt").lines().filter(s->s.startsWith("Saýt gözleg tekliplerini nädip görkezýär?|")).findFirst().orElseThrow().split("[|]");
        String[] languages={"tk","en","ru"};
        for(int k=0;k<3;k++)
            db.update("merge into article_texts(article_id,lang,title,content,tags) key(article_id,lang) values(?,?,?,?,?)",
                    id,languages[k],text[2*k],text[2*k+1],text[6+k]);
    }

    private String resource(String name) throws java.io.IOException {
        return new org.springframework.core.io.ClassPathResource(name).getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
    }

    private byte[] photo(int index) throws java.io.IOException {
        return new org.springframework.core.io.ClassPathResource("photographs/"+index+".jpg").getContentAsByteArray();
    }

    private void seedLibrary() throws java.io.IOException {
        if(db.queryForObject("select count(*) from settings where setting_key='library100'",Integer.class)>0)return;
        var authors=db.queryForList("select id,full_name from users where email like '%@demo.test' order by id");
        if(authors.isEmpty())return;
        int index=0;
        for(String line:notes.lines().toList()){
            var title=line.split("[|]")[0];
            var ids=db.queryForList("select a.id from knowledge_articles a join users u on a.author_id=u.id where a.title=? and u.email like '%@demo.test' and not exists(select 1 from media m where m.article_id=a.id and m.kind='cover')",Long.class,title);
            if(!ids.isEmpty())cover(ids.get(0),index);
            index++;
        }
        var list=new org.springframework.core.io.ClassPathResource("library.txt").getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        for(String line:list.lines().toList()){
            var fields=line.split("[|]");
            var user=authors.get(index%authors.size());
            db.update("insert into knowledge_articles(category,tags,title,content,author_id,author,created_at) values(?,?,?,?,?,?,?)",
                fields[0],fields[1],fields[2],fields[3],user.get("id"),user.get("full_name"),java.time.LocalDateTime.now().minusMinutes(100-index));
            cover(last("knowledge_articles"),index++);
        }
        if(index!=100)throw new IllegalStateException("Incomplete demo library");
        db.update("insert into settings(setting_key,enabled) values('library100',true)");
    }

    private void cover(long article,int index) throws java.io.IOException {
        var bytes=photo(index);
        db.update("insert into media(article_id,kind,mime,payload) values(?,'cover','image/jpeg',?)",article,bytes);
    }

    private void seed(){

        String[] names={"林晓","李明","王雨晴","陈浩","周宁","孙悦","张晨","赵欣","刘洋","杨帆","许静","吴桐"};
        long[] users=new long[names.length];
        for(int i=0;i<names.length;i++){
            String email=(i==0?"admin":i==1?"student":"user"+i)+"@demo.test";
            db.update("insert into users(full_name,email,password,role,created_at) values(?,?,?,?,current_timestamp)",
                    names[i],email,encoder.encode(online()?java.util.UUID.randomUUID().toString():"WebDemo2027!"),!online() && i==0?"ROLE_ADMIN":"ROLE_USER");
            users[i]=last("users");
        }
        int i=0;
        for(String line:notes.lines().toList()){
            String[] a=line.split("[|]");
            int u=i%12;
            db.update("insert into knowledge_articles(title,tags,content,category,author,author_id,hits,featured,created_at) values(?,?,?,?,?,?,?,?,?)",
                a[0],a[1],a[2],i%3==0?"Education":i%3==1?"Technology":"Science",names[u],users[u],10+i*7,i>=28,java.time.LocalDateTime.now().minusHours(30-i));
            long post=last("knowledge_articles");
            for(int k=1;k<=i%5+1;k++)
                db.update("insert into feedback(article_id,user_id,vote) values(?,?,1)",post,users[(u+k)%12]);
            if(i%4==0)db.update("insert into replies(article_id,user_id,body) values(?,?,?)",post,users[(u+2)%12], "下次实验课可以试试这个方法。#"+a[1]);
            i++;
        }
        for(String[] quiz:new String[][]{
            {"SQL 基础","哪个函数统计行数？|COUNT|SUM|MIN","哪个子句用于分组？|LIMIT|GROUP BY|WHERE","哪个关键字用于连接两张表？|ORDER BY|MAX|JOIN"},
            {"Web 基础","哪种语言描述网页结构？|HTML|CSS|SQL","哪种语言用于设置网页颜色？|SQL|CSS|HTTP","找不到页面时通常返回哪个状态码？|200|201|404"}}){
            db.update("insert into quizzes(author_id,title) values(?,?)",users[0],quiz[0]);
            long q=last("quizzes");
            for(int k=1;k<=3;k++){
                String[] a=quiz[k].split("[|]");
                db.update("insert into quiz_items(quiz_id,prompt,opt_a,opt_b,opt_c,correct) values(?,?,?,?,?,?)",q,a[0],a[1],a[2],a[3],k-1);
            }
            db.update("insert into attempts(quiz_id,user_id,score,total) values(?,?,3,3)",q,users[3]);
        }
        db.update("insert into questions(author_id,title,body) values(?,?,?)",users[1],"为什么 CSS 没有更新？","修改了样式文件，页面还是显示原来的颜色。");
        db.update("insert into answers(question_id,author_id,body,accepted) values(?,?,?,true)",last("questions"),users[0],"按 Ctrl + F5 强制刷新，再到网络面板检查 CSS 文件的请求地址。");
        db.update("insert into questions(author_id,title,body) values(?,?,?)",users[0],"测验成绩保存在哪里？","关闭浏览器后，如何再次查看以前的成绩？");
    }
    private static final String notes="""
如何组织网页结构|HTML|用 h1 标出页面主标题，用 main 包裹主要内容。设置 lang 属性可以帮助屏幕阅读器选择合适的发音。
图片的替代文本怎么写？|HTML|在 alt 属性中描述图片传递的信息。纯装饰图片可以使用空的 alt 属性，让屏幕阅读器跳过它。
用键盘填写表单|HTML|将 label 的 for 属性与输入框的 id 对应。按 Tab 键检查焦点是否依次经过所有必填项。
用 Grid 设置两栏布局|CSS|将容器设为网格，再把 grid-template-columns 设为 1fr 2fr。右栏将获得两倍于左栏的可分配宽度。
用 Flexbox 制作导航栏|CSS|给导航栏设置 display: flex，再用 flex-wrap: wrap 允许换行。缩小窗口观察菜单是否完整。
手机上的响应式布局|CSS|设置 viewport 后先设计窄屏布局。在 360 像素宽的窗口中检查长标题是否导致横向滚动。
如何实现深色模式？|CSS|把背景色和文字颜色保存到 CSS 变量中。切换主题时统一更新变量，按钮和正文就能一起改变。
更新页面中的文字|JavaScript|querySelector 返回首个匹配元素。显示用户昵称时使用 textContent，浏览器会把输入当成普通文本。
如何判断 Fetch 请求是否成功？|JavaScript|收到响应后先检查 response.ok。即使服务器返回 404，Fetch 也可能正常返回响应对象。
搜索框如何减少重复请求？|JavaScript|用户输入新字符时取消上一次计时。停止输入 220 毫秒后再发出请求，避免每次击键都访问服务器。
事件委托的实际用法|JavaScript|把点击监听器绑定到列表容器，通过 closest 找到被点击的按钮。新添加的列表项也能响应点击。
JSON 数据交换入门|JavaScript|JSON 对象的键使用双引号。收到 JSON 字符串后，可以用 JSON.parse 将其转换为对象。
GET 和 POST 有什么区别？|HTTP|读取文章使用 GET。发布评论会改变服务器保存的数据，因此提交表单时使用 POST。
常见的 HTTP 状态码|HTTP|200 表示请求成功，404 表示资源不存在，403 表示服务器拒绝访问。可以在开发者工具中查看状态码。
浏览器如何维持登录状态？|HTTP|浏览器通过 Cookie 发送会话标识。服务器查找对应会话，就能识别已登录的用户。
Spring MVC 请求流程|Java|控制器接收请求并把查询结果放入 Model。Thymeleaf 将模板与数据合并，生成浏览器显示的 HTML。
List 与 Set 的区别|Java|List 保留顺序且允许重复，Set 保留不同的元素。可以用 Set 检查三个测验选项是否重复。
在模板中显示文章列表|Java|使用 th:each 遍历文章集合，每篇文章生成一个条目。需要从 1 开始编号时，使用循环状态的 count 属性。
为什么需要主键？|SQL|主键唯一标识一条记录。两位用户可以同名，但系统能通过不同的 id 准确找到各自的文章。
外键如何关联作者？|SQL|文章的 author_id 引用用户表的 id。外键约束可以阻止写入不存在的作者编号。
用 JOIN 查询文章作者|SQL|将文章表的 author_id 和用户表的 id 关联，就能在同一行显示文章标题与作者姓名。
按分类统计阅读量|SQL|用 GROUP BY 按文章类别分组。COUNT 统计文章数，SUM 汇总各类文章的阅读量。
创建测验为什么需要事务？|SQL|测验和题目应当一起保存。如果最后一道题不符合要求，事务会回滚已经写入的记录。
如何判断测验是否及格？|算法|答对 7 道题，总共 10 道题，正确率为 70%。比较答对数乘以 100 和总题数乘以 70，可以避免提前取整。
从数据到条形图|算法|每个分类的文章数除以文章总数，就是该分类的占比。总数为零时应展示空状态，避免除零。
提交前检查 Git 修改|Git|用 git status 查看更改的文件，再用 git diff 逐行比较内容。提交前检查是否误选了本地数据库。
表单测试的三个边界情况|测试|先提交一份正确的表单，再分别测试空白内容、超长标题和重复选项，检查系统是否给出合理提示。
用浏览器查看搜索请求|测试|打开开发者工具的网络面板，在搜索框输入关键词。找到搜索请求，查看状态码、返回内容和耗时。
本地服务器的地址和端口|HTTP|127.0.0.1 指向当前计算机。端口用于区分本机运行的不同服务，本项目的演示端口为 8081。
如何检查数据库备份？|SQL|将备份保存在独立位置。把备份恢复到单独的测试数据库，再比较文章和用户数量，确认数据完整。
""";
}
