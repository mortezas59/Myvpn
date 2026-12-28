from PIL import Image, ImageDraw, ImageFont, ImageFilter
W,H=1080,2160
def F(path,size,w):
    f=ImageFont.truetype(path,size)
    try: f.set_variation_by_name(w)
    except: pass
    return f
def fa(sz,w='Bold'): return F('Vazirmatn.ttf',sz,w)
def en(sz,w='ExtraBold'): return F('Montserrat.ttf',sz,w)
def lin(size,c1,c2,horiz=False):
    g=Image.new('RGB',size); d=ImageDraw.Draw(g); n=size[0] if horiz else size[1]
    for i in range(n):
        t=i/max(n-1,1); c=tuple(int(c1[k]+(c2[k]-c1[k])*t) for k in range(3))
        d.line([(i,0),(i,size[1])] if horiz else [(0,i),(size[0],i)],fill=c)
    return g
def rtext(d,xr,y,s,font,fill):  # right aligned persian
    b=d.textbbox((0,0),s,font=font,direction='rtl'); d.text((xr-(b[2]-b[0])-b[0],y),s,font=font,fill=fill,direction='rtl')
def grad_text(img,x,y,s,font,c1,c2):
    d=ImageDraw.Draw(img); b=d.textbbox((0,0),s,font=font); w,h=b[2]-b[0],b[3]-b[1]
    m=Image.new('L',(w,h+10),0); ImageDraw.Draw(m).text((-b[0],-b[1]),s,font=font,fill=255)
    img.paste(lin((w,h+10),c1,c2,True),(x,y),m); return w,h
def render(t,out):
    img=lin((W,H),t['bg1'],t['bg2'])
    # glow blobs
    glow=Image.new('RGBA',(W,H),(0,0,0,0)); gd=ImageDraw.Draw(glow)
    gd.ellipse([-200,-150,600,500],fill=t['a1']+(70,)); gd.ellipse([600,1300,1300,2000],fill=t['a2']+(60,))
    img=Image.alpha_composite(img.convert('RGBA'),glow.filter(ImageFilter.GaussianBlur(160)))
    d=ImageDraw.Draw(img)
    # header
    icon=Image.open('../../myvpn_icon.png').convert('RGBA').resize((112,112))
    m=Image.new('L',(112,112),0); ImageDraw.Draw(m).rounded_rectangle([0,0,111,111],28,fill=255)
    fe=en(74); bw=d.textbbox((0,0),'MY VPN',font=fe)[2]
    tot=112+22+bw; x0=(W-tot)//2+30
    img.paste(icon,(x0,70),m); grad_text(img,x0+134,95,'MY VPN',fe,t['a1'],t['a2'])
    for i in range(3): d.rounded_rectangle([960,100+i*24,1015,108+i*24],4,fill=t['fg'])
    for i in range(3): d.ellipse([70,98+i*26,84,112+i*26],fill=t['fg'])
    d.text((150,82),'+',font=en(70,'Medium'),fill=t['fg'])
    # tabs
    d.rounded_rectangle([40,250,1040,350],50,fill=t['card'])
    tab=lin((480,80),t['a1'],t['a2'],True); mk=Image.new('L',(480,80),0); ImageDraw.Draw(mk).rounded_rectangle([0,0,479,79],40,fill=255)
    img.paste(tab,(550,260),mk)
    d.text((585,275),'MORTEZA_AZAD',font=en(34,'Bold'),fill=(255,255,255)); d.text((80,275),'MORTAZA_AZAD',font=en(34,'Bold'),fill=t['sub'])
    # status card + big button
    d.rounded_rectangle([40,400,1040,1010],48,fill=t['card'])
    cx,cy=540,640
    for r,a in [(230,40),(195,80)]:
        ring=Image.new('RGBA',(W,H),(0,0,0,0)); ImageDraw.Draw(ring).ellipse([cx-r,cy-r,cx+r,cy+r],fill=t['a1']+(a,)); img=Image.alpha_composite(img,ring.filter(ImageFilter.GaussianBlur(8)))
    d=ImageDraw.Draw(img)
    b=lin((320,320),t['a1'],t['a2']); bm=Image.new('L',(320,320),0); ImageDraw.Draw(bm).ellipse([0,0,319,319],fill=255); img.paste(b,(cx-160,cy-160),bm)
    d=ImageDraw.Draw(img)
    d.arc([cx-70,cy-60,cx+70,cy+80],-60,240,fill='white',width=18); d.rounded_rectangle([cx-9,cy-95,cx+9,cy+5],9,fill='white')
    s='اتصال هوشمند'; f=fa(52); bb=d.textbbox((0,0),s,font=f,direction='rtl'); d.text((cx-(bb[2]-bb[0])//2,880),s,font=f,fill=t['fg'],direction='rtl')
    s='سریع‌ترین سرور: ۱۰۲ میلی‌ثانیه'; f=fa(34,'Regular'); bb=d.textbbox((0,0),s,font=f,direction='rtl'); d.text((cx-(bb[2]-bb[0])//2,950),s,font=f,fill=t['sub'],direction='rtl')
    # server list
    rtext(d,1030,1050,'سرورها',fa(44),t['fg'])
    rows=[('Germany • VLESS','۱۰۲',True),('Sweden • VMESS','۱۰۶',True),('Finland • Trojan','۱۱۰',False),('France • VLESS','۱۱۳',False)]
    y=1130
    for name,ms,fav in rows:
        d.rounded_rectangle([40,y,1040,y+180],36,fill=t['card'])
        d.rounded_rectangle([1000,y+40,1012,y+140],6,fill=t['a1'])
        d.text((560,y+35),name,font=en(40,'Bold'),fill=t['fg'])
        d.text((560,y+100),'52.79.127.***',font=en(30,'Medium'),fill=t['sub'])
        pill=lin((200,64),t['a1'],t['a2'],True); pm=Image.new('L',(200,64),0); ImageDraw.Draw(pm).rounded_rectangle([0,0,199,63],32,fill=255); img.paste(pill,(80,y+58),pm); d=ImageDraw.Draw(img)
        s=ms+' ms'; d.text((112,y+66),s,font=fa(34),fill='white',direction='ltr')
        star='★' if fav else '☆'; d.text((320,y+55),star,font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',60),fill=t['star'] if fav else t['sub'])
        y+=205
    # bottom nav
    d.rounded_rectangle([40,1980,1040,2120],60,fill=t['card'])
    labels=['خانه','علاقه‌مندی','تست آی‌پی','تنظیمات']
    for i,l in enumerate(labels):
        xc=915-i*250; f=fa(32,'Medium'); bb=d.textbbox((0,0),l,font=f,direction='rtl')
        col=t['a1'] if i==0 else t['sub']; d.ellipse([xc-12,2010,xc+12,2034],fill=col)
        d.text((xc-(bb[2]-bb[0])//2,2050),l,font=f,fill=col,direction='rtl')
    # theme name tag
    img.convert('RGB').save(out)
T=[
 dict(name='neon',bg1=(10,12,40),bg2=(22,8,48),card=(30,30,70),fg=(240,240,255),sub=(150,150,200),a1=(0,200,255),a2=(170,60,255),star=(255,200,60)),
 dict(name='aurora',bg1=(4,30,32),bg2=(6,18,30),card=(16,52,56),fg=(230,255,248),sub=(130,190,180),a1=(30,230,160),a2=(0,150,230),star=(255,215,80)),
 dict(name='sunset',bg1=(255,246,240),bg2=(255,232,236),card=(255,255,255),fg=(40,30,50),sub=(140,120,140),a1=(255,120,60),a2=(240,50,130),star=(255,170,0)),
]
for t in T: render(t,f"theme_{t['name']}.png")
