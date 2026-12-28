from PIL import Image, ImageDraw, ImageFont, ImageFilter
W,H=1080,2160
def F(p,s,w):
    f=ImageFont.truetype(p,s)
    try:f.set_variation_by_name(w)
    except:pass
    return f
def fa(s,w='Bold'):return F('Vazirmatn.ttf',s,w)
def en(s,w='ExtraBold'):return F('Montserrat.ttf',s,w)
def lin(size,c1,c2,horiz=False):
    g=Image.new('RGB',size);d=ImageDraw.Draw(g);n=size[0] if horiz else size[1]
    for i in range(n):
        t=i/max(n-1,1);c=tuple(int(c1[k]+(c2[k]-c1[k])*t) for k in range(3))
        d.line([(i,0),(i,size[1])] if horiz else [(0,i),(size[0],i)],fill=c)
    return g
def paste_grad(img,box,c1,c2,r,horiz=True):
    x0,y0,x1,y1=box;w,h=x1-x0,y1-y0
    m=Image.new('L',(w,h),0);ImageDraw.Draw(m).rounded_rectangle([0,0,w-1,h-1],r,fill=255)
    img.paste(lin((w,h),c1,c2,horiz),(x0,y0),m)
def tw(d,s,f,rtl=False):
    b=d.textbbox((0,0),s,font=f,direction='rtl' if rtl else None);return b[2]-b[0],b
def rtext(d,xr,y,s,f,fill):
    w,b=tw(d,s,f,True);d.text((xr-w-b[0],y),s,font=f,fill=fill,direction='rtl')
def ctext(d,cx,y,s,f,fill,rtl=True):
    w,b=tw(d,s,f,rtl);d.text((cx-w//2-b[0],y),s,font=f,fill=fill,direction='rtl' if rtl else None)
def glow(img,box,col,a,blur):
    g=Image.new('RGBA',img.size,(0,0,0,0));ImageDraw.Draw(g).ellipse(box,fill=col+(a,))
    return Image.alpha_composite(img,g.filter(ImageFilter.GaussianBlur(blur)))
def flag(d,x,y,cols):
    h=14
    for i,c in enumerate(cols):d.rectangle([x,y+i*h,x+52,y+(i+1)*h],fill=c)
def gauge(d,x,y,c):
    d.arc([x,y,x+40,y+40],150,390,fill=c,width=5);d.line([x+20,y+22,x+31,y+11],fill=c,width=5)
NL=[(174,28,40),(255,255,255),(33,70,139)];DE=[(0,0,0),(221,0,0),(255,206,0)];FI=[(255,255,255),(0,53,128),(255,255,255)];SE=[(0,106,167),(254,204,0),(0,106,167)]
def render(t,out):
    img=lin((W,H),t['bg1'],t['bg2']).convert('RGBA')
    img=glow(img,[-250,-200,600,500],t['a1'],60,170);img=glow(img,[600,1400,1300,2100],t['a2'],55,170)
    d=ImageDraw.Draw(img)
    # header
    d.rounded_rectangle([30,40,1050,190],60,fill=t['card'])
    icon=Image.open('../../myvpn_icon.png').convert('RGBA').resize((96,96))
    m=Image.new('L',(96,96),0);ImageDraw.Draw(m).rounded_rectangle([0,0,95,95],24,fill=255)
    fe=en(64);w,b=tw(d,'MY VPN',fe)
    img.paste(icon,(810,67),m)
    tm=Image.new('L',(w+4,90),0);ImageDraw.Draw(tm).text((-b[0],-b[1]+5),'MY VPN',font=fe,fill=255)
    img.paste(lin((w+4,90),t['a1'],t['a2'],True),(790-w,75),tm)
    d=ImageDraw.Draw(img)
    for i in range(3):d.rounded_rectangle([930,92+i*22,975,99+i*22],4,fill=t['fg'])
    d.text((80,62),'+',font=en(76,'Medium'),fill=t['fg'])
    # sub tabs
    paste_grad(img,(560,225,1050,315),t['a1'],t['a2'],45)
    d=ImageDraw.Draw(img)
    ctext(d,805,248,'MORTEZA_AZAD (94)',en(30,'Bold'),(255,255,255),False)
    d.rounded_rectangle([30,225,540,315],45,fill=t['card'])
    ctext(d,285,248,'MORTAZA_AZAD (210)',en(30,'Bold'),t['sub'],False)
    # sub info card
    d.rounded_rectangle([30,345,1050,600],44,fill=t['card'])
    rtext(d,1000,375,'MORTEZA_AZAD',en(40,'Bold'),t['fg'])
    rtext(d,1000,435,'۹۴ سرور  •  به‌روزرسانی: ۲ ساعت پیش',fa(32,'Regular'),t['sub'])
    d.line([70,505,1010,505],fill=t['line'],width=2)
    icons=[('↻','به‌روزرسانی'),('P','ری‌استارت'),('⇅','مرتب‌سازی'),('✕','حذف نامعتبر')]
    for i,(ic,lab) in enumerate(icons):
        cx=925-i*252
        d.rounded_rectangle([cx-118,520,cx+118,585],32,fill=t['chip'])
        ctext(d,cx+25,532,lab,fa(26,'Medium'),t['fg'])
        d.ellipse([cx-110,530,cx-65,575],fill=t['a1'] if i!=3 else (235,80,100))
        if ic=='P':
            ex,ey=cx-87,553;d.arc([ex-13,ey-11,ex+13,ey+15],-60,240,fill='white',width=4);d.line([ex,ey-16,ex,ey],fill='white',width=4)
        else: ctext(d,cx-87,527,ic,F('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',32,''),(255,255,255),False)
    # grid
    rtext(d,1040,630,'سرورها',fa(42),t['fg'])
    srv=[('VLESS • Speed','Netherlands',NL,'۱۵۲',True),('VLESS • Speed','Germany',DE,'۱۳۸',False),('Trojan • Speed','Finland',FI,'۱۷۹',False),('VLESS • Fast','Sweden',SE,'۱۵۹',False),('Trojan • Speed','Netherlands',NL,'۱۸۷',False),('VLESS • Speed','Germany',DE,'۱۸۱',False),('VMess • Pro','Finland',FI,'۲۰۰',False),('Trojan • Speed','Sweden',SE,'۱۹۵',False)]
    for i,(n,c,fl,ms,sel) in enumerate(srv):
        col=i%2;row=i//2;x0=555 if col==0 else 30;y0=710+row*250;x1=x0+495;y1=y0+225
        if sel:
            img=glow(img,[x0-10,y0-10,x1+10,y1+10],t['a1'],90,25);d=ImageDraw.Draw(img)
            paste_grad(img,(x0,y0,x1,y1),t['selA'],t['selB'],36);d=ImageDraw.Draw(img)
            d.rounded_rectangle([x0,y0,x1,y1],36,outline=t['a1'],width=3)
        else: d.rounded_rectangle([x0,y0,x1,y1],36,fill=t['card'])
        d.text((x0+40,y0+35),n,font=en(34,'Bold'),fill=t['fg'])
        flag(d,x0+40,y0+100,fl);d.text((x0+110,y0+96),c,font=en(30,'Medium'),fill=t['sub'])
        star='★' if i<2 else '☆'
        d.text((x1-70,y0+30),star,font=F('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',44,''),fill=(255,200,60) if i<2 else t['sub'])
        gauge(d,x0+40,y0+160,(255,190,60))
        d.rounded_rectangle([x0+100,y0+152,x0+330,y0+205],27,fill=t['ping'])
        ctext(d,x0+215,y0+157,ms+' میلی‌ثانیه',fa(30,'Bold'),t['pingT'])
    # bottom bar (floating)
    img=glow(img,[100,1720,980,1980],t['a2'],50,60);d=ImageDraw.Draw(img)
    d.rounded_rectangle([30,1740,1050,1960],60,fill=t['bar'])
    # connect button
    cx,cy=160,1850
    for r,a in [(118,45),(100,80)]:
        img=glow(img,[cx-r,cy-r,cx+r,cy+r],t['con1'],a,10)
    d=ImageDraw.Draw(img)
    b=lin((180,180),t['con1'],t['con2']);bm=Image.new('L',(180,180),0);ImageDraw.Draw(bm).ellipse([0,0,179,179],fill=255);img.paste(b,(cx-90,cy-90),bm)
    d=ImageDraw.Draw(img)
    d.arc([cx-42,cy-36,cx+42,cy+48],-60,240,fill='white',width=11);d.rounded_rectangle([cx-6,cy-58,cx+6,cy+2],6,fill='white')
    # test button
    tx,ty=350,1850
    d.ellipse([tx-62,ty-62,tx+62,ty+62],fill=t['chip'],outline=t['a1'],width=3)
    d.polygon([(tx+8,ty-38),(tx-22,ty+6),(tx-2,ty+6),(tx-10,ty+38),(tx+22,ty-8),(tx+2,ty-8)],fill=t['a1'])
    # status
    rtext(d,1000,1790,'متصل شد',fa(44),(60,230,150))
    d.ellipse([1005,1808,1027,1830],fill=(60,230,150))
    flag(d,935,1878,NL)
    rtext(d,915,1868,'Netherlands  •',en(30,'Medium'),t['sub'])
    d.rounded_rectangle([510,1866,690,1914],24,fill=t['ping']);ctext(d,600,1870,'۱۵۲ ms',fa(28,'Bold'),t['pingT'])
    # bottom nav
    nav=['تنظیمات','تست آی‌پی','علاقه‌مندی','خانه']
    for i,s in enumerate(nav):
        cx=135+i*270;c=t['a1'] if i==3 else t['sub']
        d.ellipse([cx-10,2010,cx+10,2030],fill=c);ctext(d,cx,2045,s,fa(32,'Medium'),c)
    img.convert('RGB').save(out)
neon=dict(bg1=(10,12,40),bg2=(22,8,48),card=(30,30,70),fg=(240,244,255),sub=(150,160,200),a1=(0,200,255),a2=(170,60,255),line=(55,55,105),chip=(42,42,92),selA=(20,70,120),selB=(70,30,130),ping=(20,70,60),pingT=(90,240,170),bar=(26,24,62),con1=(0,220,170),con2=(0,140,255))
sky=dict(bg1=(232,246,255),bg2=(214,236,255),card=(255,255,255),fg=(20,40,70),sub=(110,130,160),a1=(0,170,255),a2=(60,110,255),line=(225,235,245),chip=(236,246,255),selA=(215,240,255),selB=(225,228,255),ping=(220,248,235),pingT=(10,150,90),bar=(255,255,255),con1=(0,200,160),con2=(0,120,255))
render(neon,'v3_neon.png');render(sky,'v3_sky.png')
a=Image.open('v3_neon.png');b=Image.open('v3_sky.png')
c=Image.new('RGB',(2*W+40,H),(0,0,0));c.paste(a,(0,0));c.paste(b,(W+40,0));c.resize((c.width//2,c.height//2)).save('v3_both.png')
