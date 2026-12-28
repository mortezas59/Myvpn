exec(open('v3home.py').read().split('NL=[')[0])
DJ='/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
def plane(d,cx,cy,s,c):
    d.polygon([(cx-s,cy),(cx+s,cy-s*0.8),(cx+s*0.4,cy+s*0.9),(cx+s*0.05,cy+s*0.2)],fill=c)
    d.line([(cx+s,cy-s*0.8),(cx+s*0.05,cy+s*0.2),(cx-s*0.05,cy+s*0.75)],fill=c,width=4)
def row(img,d,t,y,title,sub,iconfn,arrow=True,h=150):
    d.rounded_rectangle([40,y,1040,y+h],40,fill=t['card'])
    d.ellipse([900,y+h//2-45,990,y+h//2+45],fill=t['chip']);iconfn(d,945,y+h//2)
    rtext(d,870,y+(28 if sub else h//2-28),title,fa(40),t['fg'])
    if sub: rtext(d,870,y+88,sub,fa(28,'Regular'),t['sub'])
    if arrow: d.text((80,y+h//2-30),'‹',font=F(DJ,52,''),fill=t['sub'])
def render(t,out):
    img=lin((W,H),t['bg1'],t['bg2']).convert('RGBA')
    img=glow(img,[-250,-200,600,500],t['a1'],60,170);img=glow(img,[600,1400,1300,2100],t['a2'],55,170)
    d=ImageDraw.Draw(img)
    rtext(d,920,70,'درباره',fa(52),t['fg']);d.text((960,62),'→',font=F(DJ,58,''),fill=t['fg'])
    # header card
    img=glow(img,[240,170,840,640],t['a1'],55,80);d=ImageDraw.Draw(img)
    d.rounded_rectangle([40,180,1040,700],56,fill=t['card'])
    icon=Image.open('../../myvpn_icon.png').convert('RGBA').resize((200,200))
    m=Image.new('L',(200,200),0);ImageDraw.Draw(m).rounded_rectangle([0,0,199,199],50,fill=255)
    img=glow(img,[420,220,660,460],t['a2'],90,30);img.paste(icon,(440,230),m);d=ImageDraw.Draw(img)
    fe=en(70);w,b=tw(d,'MY VPN',fe)
    tm=Image.new('L',(w+4,100),0);ImageDraw.Draw(tm).text((-b[0],-b[1]+5),'MY VPN',font=fe,fill=255)
    img.paste(lin((w+4,100),t['a1'],t['a2'],True),(540-w//2,460),tm);d=ImageDraw.Draw(img)
    paste_grad(img,(430,560,650,616),t['a1'],t['a2'],28);d=ImageDraw.Draw(img)
    ctext(d,540,566,'نسخه ۳',fa(32),(255,255,255))
    ctext(d,540,632,'طراحی و ساخت: مهندس صفی‌زاده',fa(34,'Medium'),t['a1'])
    # telegram big card
    y=740
    img=glow(img,[80,y,1000,y+300],(40,160,230),70,40);d=ImageDraw.Draw(img)
    paste_grad(img,(40,y,1040,y+300),(42,171,238),(34,120,220),48);d=ImageDraw.Draw(img)
    d.ellipse([850,y+50,990,y+190],fill=(255,255,255,60) if False else (90,195,245))
    plane(d,918,y+120,40,(255,255,255))
    rtext(d,820,y+55,'کانال تلگرام طراح',fa(46),(255,255,255))
    rtext(d,820,y+125,'خبر نسخه‌های تازه و سرورهای جدید',fa(30,'Regular'),(225,240,255))
    d.rounded_rectangle([80,y+205,400,y+272],34,fill=(255,255,255))
    ctext(d,240,y+215,'عضویت',fa(36),(30,120,210))
    # update + share
    def upd(d,cx,cy):ctext(d,cx,cy-30,'↻',F(DJ,48,''),t['a1'],False)
    def share(d,cx,cy):
        for px,py in [(cx+18,cy-22),(cx-20,cy),(cx+18,cy+22)]:d.ellipse([px-10,py-10,px+10,py+10],fill=t['a1'])
        d.line([(cx+18,cy-22),(cx-20,cy),(cx+18,cy+22)],fill=t['a1'],width=5)
    def code(d,cx,cy):ctext(d,cx,cy-26,'</>',en(34,'Bold'),t['a1'],False)
    def lic(d,cx,cy):d.ellipse([cx-16,cy-26,cx+16,cy+6],outline=t['a1'],width=5);d.polygon([(cx-14,cy+2),(cx-20,cy+30),(cx,cy+18),(cx+20,cy+30),(cx+14,cy+2)],fill=t['a1'])
    row(img,d,t,1080,'بررسی به‌روزرسانی','شما آخرین نسخه را دارید ✓',upd,arrow=False)
    d.rounded_rectangle([80,1080+45,330,1080+105],30,fill=t['chip']);ctext(d,205,1080+55,'بررسی',fa(30),t['a1'])
    row(img,d,t,1250,'اشتراک‌گذاری برنامه','لینک دانلود را برای دوستانت بفرست',share)
    # small bottom rows
    y=1440
    d.rounded_rectangle([40,y,1040,y+250],40,fill=t['card'])
    d.line([90,y+125,990,y+125],fill=t['line'],width=2)
    for i,(s,fn) in enumerate([('کد منبع',code),('مجوزهای منبع باز',lic)]):
        yy=y+i*125
        d.ellipse([915,yy+27,985,yy+97],fill=t['chip']);fn(d,950,yy+62)
        rtext(d,880,yy+38,s,fa(34,'Medium'),t['fg'])
        d.text((80,yy+30),'‹',font=F(DJ,48,''),fill=t['sub'])
    ctext(d,540,1760,'v2.4.8',en(30,'Medium'),t['sub'],False)
    img.convert('RGB').save(out)
neon=dict(bg1=(10,12,40),bg2=(22,8,48),card=(30,30,70),fg=(240,244,255),sub=(150,160,200),a1=(0,200,255),a2=(170,60,255),line=(55,55,105),chip=(42,42,92))
sky=dict(bg1=(232,246,255),bg2=(214,236,255),card=(255,255,255),fg=(20,40,70),sub=(110,130,160),a1=(0,170,255),a2=(60,110,255),line=(225,235,245),chip=(236,246,255))
render(neon,'about_neon.png');render(sky,'about_sky.png')
