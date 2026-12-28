exec(open('themes.py').read().split('T=[')[0])
t=dict(bg1=(10,12,40),bg2=(22,8,48),card=(30,30,70),fg=(240,240,255),sub=(150,150,200),a1=(0,200,255),a2=(170,60,255),star=(255,200,60))
SYM=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',54)
def base(title):
    img=lin((W,H),t['bg1'],t['bg2']).convert('RGBA')
    glow=Image.new('RGBA',(W,H),(0,0,0,0)); gd=ImageDraw.Draw(glow)
    gd.ellipse([-200,-150,600,500],fill=t['a1']+(60,)); gd.ellipse([600,1300,1300,2000],fill=t['a2']+(50,))
    img=Image.alpha_composite(img,glow.filter(ImageFilter.GaussianBlur(160)))
    d=ImageDraw.Draw(img)
    d.text((70,80),'←',font=SYM,fill=t['fg'])  # back arrow (RTL shows on right normally)
    rtext(d,1020,70,title,fa(58),t['fg'])
    return img,d
def gpaste(img,box,r):
    x0,y0,x1,y1=box; g=lin((x1-x0,y1-y0),t['a1'],t['a2'],True); m=Image.new('L',g.size,0); ImageDraw.Draw(m).rounded_rectangle([0,0,g.size[0]-1,g.size[1]-1],r,fill=255); img.paste(g,(x0,y0),m)
def toggle(img,d,x,y,on):
    if on: gpaste(img,(x,y,x+130,y+70),35); d.ellipse([x+66,y+6,x+124,y+64],fill='white')
    else: d.rounded_rectangle([x,y,x+130,y+70],35,fill=(60,60,100)); d.ellipse([x+6,y+6,x+64,y+64],fill=t['sub'])
def row_toggle(img,d,y,title,desc,on):
    d.rounded_rectangle([40,y,1040,y+190],36,fill=t['card'])
    rtext(d,1000,y+30,title,fa(44),t['fg']); rtext(d,1000,y+105,desc,fa(32,'Regular'),t['sub'])
    toggle(img,d,80,y+60,on)
def save(img,n): img.convert('RGB').save(n)

# 1 home
render(dict(t,name='x'),'ov1_home.png')

# 2 drawer
img=Image.open('ov1_home.png').convert('RGBA'); dark=Image.new('RGBA',(W,H),(0,0,0,150)); img=Image.alpha_composite(img,dark)
d=ImageDraw.Draw(img); d.rounded_rectangle([250,0,1120,H],50,fill=(20,18,52))
icon=Image.open('../../myvpn_icon.png').convert('RGBA').resize((180,180)); m=Image.new('L',(180,180),0); ImageDraw.Draw(m).rounded_rectangle([0,0,179,179],44,fill=255)
img.paste(icon,(575,80),m); grad_text(img,520,290,'MY VPN',en(70),t['a1'],t['a2']); d=ImageDraw.Draw(img)
items=['اشتراک‌ها','تنظیمات به تفکیک برنامه','تنظیمات مسیریابی','فایل‌های منبع جغرافیایی','تنظیمات','گزارشات','بررسی به‌روزرسانی','پشتیبان‌گیری و بازیابی','بازگشت به تنظیمات اولیه','درباره']
y=440
for i,s in enumerate(items):
    if i==5: d.line([(300,y-20),(1030,y-20)],fill=(60,60,100),width=3); y+=10
    d.rounded_rectangle([965,y+12,1005,y+52],10,outline=t['a1'],width=5)
    rtext(d,935,y,s,fa(44,'Medium'),t['fg']); y+=150
save(img,'ov2_menu.png')

# 3 favorites
img,d=base('علاقه‌مندی‌ها')
rtext(d,1020,200,'سرورهایی که ستاره زدی، با آپدیت پاک نمی‌شن',fa(34,'Regular'),t['sub'])
y=300
for name,ms in [('Germany • VLESS','۱۰۲'),('Sweden • VMESS','۱۰۶'),('Turkey • Trojan','۱۲۰')]:
    d.rounded_rectangle([40,y,1040,y+180],36,fill=t['card']); d.rounded_rectangle([1000,y+40,1012,y+140],6,fill=t['a1'])
    d.text((560,y+35),name,font=en(40,'Bold'),fill=t['fg']); d.text((560,y+100),'52.79.127.***',font=en(30,'Medium'),fill=t['sub'])
    gpaste(img,(80,y+58,280,y+122),32); d=ImageDraw.Draw(img); d.text((112,y+66),ms+' ms',font=fa(34),fill='white')
    d.text((320,y+55),'★',font=SYM,fill=t['star']); y+=205
gpaste(img,(140,1000,940,1130),65); d=ImageDraw.Draw(img); s='اتصال به سریع‌ترین علاقه‌مندی'; f=fa(44); b=d.textbbox((0,0),s,font=f,direction='rtl'); d.text((540-(b[2]-b[0])//2,1030),s,font=f,fill='white',direction='rtl')
save(img,'ov3_fav.png')

# 4 IP test
img,d=base('تست آی‌پی و نشتی')
d.rounded_rectangle([40,220,1040,760],48,fill=t['card'])
rtext(d,1000,260,'آی‌پی خروجی',fa(38,'Regular'),t['sub']); grad_text(img,80,330,'185.220.101.42',en(80),t['a1'],t['a2']); d=ImageDraw.Draw(img)
rtext(d,1000,470,'کشور: آلمان 🇩🇪'.replace(' 🇩🇪',''),fa(50),t['fg']); rtext(d,1000,560,'شهر: فرانکفورت • ارائه‌دهنده: Hetzner',fa(36,'Regular'),t['sub']); rtext(d,1000,640,'تأخیر: ۱۰۲ میلی‌ثانیه',fa(36,'Regular'),t['sub'])
d.rounded_rectangle([40,800,1040,1400],48,fill=t['card'])
rtext(d,1000,840,'بررسی نشتی',fa(48),t['fg'])
for i,(k,v) in enumerate([('نشت آی‌پی','بدون نشت'),('نشت DNS','بدون نشت'),('نشت WebRTC','بدون نشت')]):
    yy=940+i*140; rtext(d,1000,yy,k,fa(42,'Medium'),t['fg'])
    d.rounded_rectangle([80,yy-5,380,yy+70],37,fill=(20,120,90)); d.text((120,yy+5),'✓',font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',44),fill='white'); rtext(d,350,yy+4,v,fa(38),'white')
row_toggle(img,d,1450,'رفرش خودکار آی‌پی','به‌روزرسانی آی‌پی بلافاصله بعد از اتصال',True); d=ImageDraw.Draw(img)
gpaste(img,(140,1720,940,1850),65); d=ImageDraw.Draw(img); s='تست دوباره'; f=fa(46); b=d.textbbox((0,0),s,font=f,direction='rtl'); d.text((540-(b[2]-b[0])//2,1748),s,font=f,fill='white',direction='rtl')
save(img,'ov4_ip.png')

# 5 settings
img,d=base('تنظیمات')
d.rounded_rectangle([40,200,1040,440],36,fill=(90,20,40),outline=(255,90,110),width=4)
rtext(d,1000,225,'⚠ بهینه‌سازی باتری را خاموش کنید'.replace('⚠ ',''),fa(44),(255,140,150)); rtext(d,1000,300,'وگرنه اندروید با خاموش شدن صفحه، اتصال را قطع می‌کند.',fa(32,'Regular'),(255,200,205)); rtext(d,1000,360,'برای رفع، ضربه بزنید',fa(32,'Medium'),(255,140,150))
y=480
for a,b_,on in [('مسدودسازی تبلیغات و ردیاب','تبلیغات، ردیاب‌ها و سایت‌های مخرب',False),('اتصال مجدد خودکار','قطع شد؟ وصل به سریع‌ترین سرور بعدی',True),('به‌روزرسانی خودکار اشتراک','هر ۶ ساعت + تست سریع‌ترین سرور',True),('رفرش خودکار آی‌پی','نمایش آی‌پی بلافاصله بعد از اتصال',True)]:
    row_toggle(img,d,y,a,b_,on); d=ImageDraw.Draw(img); y+=215
d.rounded_rectangle([40,y,1040,y+190],36,fill=t['card']); rtext(d,1000,y+30,'حالت نمایش',fa(44),t['fg']); rtext(d,1000,y+105,'روشن (آسمانی) / تاریک (نئون)',fa(32,'Regular'),t['sub'])
gpaste(img,(80,y+55,330,y+135),40); d=ImageDraw.Draw(img); rtext(d,290,y+65,'تاریک',fa(38),'white'); y+=215
d.rounded_rectangle([40,y,1040,y+150],36,fill=t['card']); rtext(d,1000,y+45,'زبان: فارسی',fa(44),t['fg'])
save(img,'ov5_settings.png')

# 6 per-app
img,d=base('تفکیک برنامه')
d.rounded_rectangle([40,200,1040,900],48,fill=t['card']); rtext(d,1000,240,'حالت مسیریابی',fa(50),t['fg'])
for i,(a,b_,sel) in enumerate([('فقط اپلیکیشن‌های انتخابی','فقط برنامه‌های انتخاب‌شده از VPN استفاده کنند',False),('همه به جز اپلیکیشن‌های انتخابی','برنامه‌های انتخاب‌شده VPN را دور بزنند',True)]):
    yy=350+i*230; d.ellipse([930,yy+5,990,yy+65],outline=t['a1'],width=6)
    if sel: d.ellipse([945,yy+20,975,yy+50],fill=t['a1'])
    rtext(d,900,yy,a,fa(44),t['fg']); rtext(d,900,yy+80,b_,fa(32,'Regular'),t['sub'])
gpaste(img,(80,1000,1000,1140),40); d=ImageDraw.Draw(img); s='انتخاب اپلیکیشن‌ها'; f=fa(48); b=d.textbbox((0,0),s,font=f,direction='rtl'); d.text((540-(b[2]-b[0])//2,1035),s,font=f,fill='white',direction='rtl')
s='۳ اپلیکیشن انتخاب شد'; f=fa(38,'Medium'); b=d.textbbox((0,0),s,font=f,direction='rtl'); d.text((540-(b[2]-b[0])//2,1180),s,font=f,fill=t['sub'],direction='rtl')
y=1300
for s in ['همراه بانک','دیوار','اسنپ']:
    d.rounded_rectangle([40,y,1040,y+140],30,fill=t['card']); d.rounded_rectangle([920,y+30,1000,y+110],20,fill=(60,60,110)); rtext(d,890,y+40,s,fa(42,'Medium'),t['fg']); gpaste(img,(90,y+45,140,y+95),12); d=ImageDraw.Draw(img); d.text((98,y+42),'✓',font=ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',40),fill='white'); y+=165
rtext(d,1020,1820,'تغییرات فوراً روی اتصال اعمال می‌شود',fa(34,'Regular'),t['sub'])
save(img,'ov6_perapp.png')

# 7 reports
img,d=base('گزارشات')
gpaste(img,(780,200,1040,280),40); d=ImageDraw.Draw(img); rtext(d,1000,212,'همه',fa(38),'white')
d.rounded_rectangle([480,200,760,280],40,fill=t['card']); rtext(d,730,212,'فقط خطاها',fa(38),t['sub'])
y=320
logs=[('۱۶:۰۲:۱۴','اتصال برقرار شد','Germany • VLESS — ۱۰۲ میلی‌ثانیه',(30,200,130)),('۱۶:۰۱:۵۸','خطا: سرور جواب نداد','زمان انتظار تمام شد (context deadline exceeded) — سرور بعدی امتحان شد',(255,90,110)),('۱۶:۰۱:۴۰','اتصال قطع شد','اتصال مجدد خودکار فعال شد',(255,190,60)),('۱۵:۵۹:۰۲','به‌روزرسانی اشتراک','MORTEZA_AZAD: ۹۳ سرور',(0,200,255))]
for tm,ti,de,c in logs:
    d.rounded_rectangle([40,y,1040,y+250],36,fill=t['card']); d.rounded_rectangle([1000,y+40,1014,y+210],7,fill=c)
    rtext(d,970,y+30,ti,fa(42),t['fg']); d.text((80,y+35),tm,font=fa(34,'Medium'),fill=t['sub'])
    words=de; rtext(d,970,y+110,words[:46],fa(32,'Regular'),t['sub'])
    if len(words)>46: rtext(d,970,y+165,words[46:],fa(32,'Regular'),t['sub'])
    y+=275
for i,s in enumerate(['کپی','اشتراک','پاک کردن']):
    x=740-i*330; d.rounded_rectangle([x,1900,x+290,2010],55,fill=t['card']); f=fa(40); b=d.textbbox((0,0),s,font=f,direction='rtl'); d.text((x+145-(b[2]-b[0])//2,1925),s,font=f,fill=t['a1'],direction='rtl')
save(img,'ov7_logs.png')

# 8 about
img,d=base('درباره')
icon=Image.open('../../myvpn_icon.png').convert('RGBA').resize((220,220)); m=Image.new('L',(220,220),0); ImageDraw.Draw(m).rounded_rectangle([0,0,219,219],54,fill=255); img.paste(icon,(430,220),m)
grad_text(img,365,470,'MY VPN',en(84),t['a1'],t['a2']); d=ImageDraw.Draw(img)
s='طراحی و ساخت: مهندس صفی‌زاده'; f=fa(46); b=d.textbbox((0,0),s,font=f,direction='rtl'); d.text((540-(b[2]-b[0])//2,600),s,font=f,fill=t['a1'],direction='rtl')
y=730
for s,hl in [('کانال تلگرام طراح',True),('کد منبع',False),('مجوزهای منبع باز',False),('حریم خصوصی',False)]:
    d.rounded_rectangle([40,y,1040,y+150],36,fill=t['card']); rtext(d,960,y+42,s,fa(44,'Bold' if hl else 'Medium'),t['fg'])
    if hl: d.text((80,y+50),'t.me/myapps717',font=en(34,'SemiBold'),fill=t['a1'])
    y+=175
s='v2.4.8 • com.myvpn.app'; f=en(34,'Medium'); b=d.textbbox((0,0),s,font=f); d.text((540-(b[2]-b[0])//2,1520),s,font=f,fill=t['sub'])
save(img,'ov8_about.png')

# contact sheet
names=[('ov1_home.png','خانه'),('ov2_menu.png','منو'),('ov3_fav.png','علاقه‌مندی'),('ov4_ip.png','تست آی‌پی'),('ov5_settings.png','تنظیمات'),('ov6_perapp.png','تفکیک برنامه'),('ov7_logs.png','گزارشات'),('ov8_about.png','درباره')]
tw,th=540,1080; pad=40; cols=4
sheet=Image.new('RGB',(cols*(tw+pad)+pad,2*(th+130)+pad+140),(14,12,34)); sd=ImageDraw.Draw(sheet)
grad_text(sheet,pad,40,'MY VPN',en(70),t['a1'],t['a2']); sd=ImageDraw.Draw(sheet); rtext(sd,sheet.size[0]-pad,45,'نمای کلی برنامه — تم تاریک نئون',fa(52),t['fg'])
for i,(n,l) in enumerate(names):
    r,c=divmod(i,cols); x=pad+(3-c)*(tw+pad); y=170+r*(th+130)
    im=Image.open(n).resize((tw,th),Image.LANCZOS); mk=Image.new('L',(tw,th),0); ImageDraw.Draw(mk).rounded_rectangle([0,0,tw-1,th-1],36,fill=255); sheet.paste(im,(x,y),mk)
    f=fa(44); b=sd.textbbox((0,0),l,font=f,direction='rtl'); sd.text((x+tw//2-(b[2]-b[0])//2,y+th+25),l,font=f,fill=t['fg'],direction='rtl')
sheet.save('overview_neon.png'); print(sheet.size)
